package edu.proyecto.texto.core;

import edu.proyecto.texto.api.Context;
import edu.proyecto.texto.api.ProcessingMode;
import edu.proyecto.texto.api.Result;
import edu.proyecto.texto.api.Strategy;
import edu.proyecto.texto.api.TextAnalysis;
import edu.proyecto.texto.domain.Decision;
import edu.proyecto.texto.domain.ExecutionRecord;
import edu.proyecto.texto.domain.Thresholds;
import edu.proyecto.texto.domain.rules.DefaultRule;
import edu.proyecto.texto.domain.rules.ExperimentalModeRule;
import edu.proyecto.texto.domain.rules.HighLoadRule;
import edu.proyecto.texto.domain.rules.PrecisionModeRule;
import edu.proyecto.texto.domain.rules.SelectionRule;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Motor adaptativo: Monitor → Selector (reglas) → Plugin → Resultado → Registro.
 *
 * <p>Se construye por composición de {@link PluginRegistry}, {@link StrategySelector} y
 * {@link MetricsMonitor}. Si el componente elegido falla, ejecuta el de respaldo en la misma petición.
 * Cada ejecución se notifica a los {@link ExecutionListener} (consola, base de datos...).</p>
 */
public final class AdaptiveEngine {

    private static final Logger LOG = System.getLogger(AdaptiveEngine.class.getName());

    private final PluginRegistry registry;
    private final StrategySelector selector;
    private final MetricsMonitor monitor;
    private final String fallbackId;
    private final List<ExecutionListener> listeners = new CopyOnWriteArrayList<>();

    public AdaptiveEngine(PluginRegistry registry, StrategySelector selector, MetricsMonitor monitor, String fallbackId) {
        this.registry = Objects.requireNonNull(registry);
        this.selector = Objects.requireNonNull(selector);
        this.monitor = Objects.requireNonNull(monitor);
        this.fallbackId = Objects.requireNonNull(fallbackId);
    }

    /** Arma el motor completo desde la configuración: carga plugins por Reflection y crea las reglas. */
    public static AdaptiveEngine create(AdaptiveConfig config, PluginLoader loader) throws PluginLoadException {
        PluginRegistry registry = PluginRegistry.load(config.plugins(), loader);
        for (String required : List.of(config.fallbackStrategy(), config.routing().defaultStrategy())) {
            if (!registry.contains(required)) {
                throw new PluginLoadException("Plugin obligatorio no disponible: '" + required + "'. Errores: "
                        + registry.loadErrors());
            }
        }
        Thresholds t = config.thresholds();
        AdaptiveConfig.Routing r = config.routing();
        List<SelectionRule> rules = List.of(
                new PrecisionModeRule(r.precision(), t.maxPreciseChars()),
                new ExperimentalModeRule(r.experimental()),
                new HighLoadRule(r.large(), t.largeTextChars(), t.highLatencyMs()),
                new DefaultRule(r.defaultStrategy()));
        StrategySelector selector = new StrategySelector(rules, t.maxFailureStreak(), config.fallbackStrategy());
        return new AdaptiveEngine(registry, selector, new MetricsMonitor(t.windowSize()), config.fallbackStrategy());
    }

    public void addListener(ExecutionListener listener) { listeners.add(listener); }

    public PluginRegistry registry() { return registry; }

    public MetricsMonitor monitor() { return monitor; }

    public StrategySelector selector() { return selector; }

    /** Procesa un texto: mide, decide, ejecuta, (respalda si falla) y registra. */
    public Outcome process(String text, ProcessingMode mode) {
        if (text == null) throw new IllegalArgumentException("El texto no puede ser nulo");
        Objects.requireNonNull(mode, "mode");

        Context context = Context.of(text, mode, monitor.snapshot());
        Decision decision = selector.select(context, registry);
        List<ExecutionRecord> attempts = new ArrayList<>();

        String why = decision.ruleName() + ": " + decision.reason();
        Result<TextAnalysis> result = run(decision.strategyId(), text, mode, why, attempts);

        boolean fallbackUsed = false;
        if (!result.isSuccess() && !decision.strategyId().equals(fallbackId) && registry.contains(fallbackId)) {
            result = run(fallbackId, text, mode, "respaldo tras el fallo de '" + decision.strategyId() + "'", attempts);
            fallbackUsed = true;
        }
        return new Outcome(decision, result, attempts, fallbackUsed);
    }

    private Result<TextAnalysis> run(String id, String text, ProcessingMode mode, String reason, List<ExecutionRecord> attempts) {
        Strategy<String, TextAnalysis> strategy = registry.strategy(id)
                .orElseThrow(() -> new IllegalStateException("Componente inexistente: " + id));
        Result<TextAnalysis> result = strategy.execute(text);

        String error = result instanceof Result.Failure<TextAnalysis> f ? f.error() : null;
        ExecutionRecord record = ExecutionRecord.now(id, mode, text.length(), result.elapsedMs(),
                result.isSuccess(), reason, error);
        monitor.record(record);
        attempts.add(record);
        notifyListeners(record);
        return result;
    }

    private void notifyListeners(ExecutionRecord record) {
        for (ExecutionListener l : listeners) {
            try {
                l.onExecution(record);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Un listener falló y se ignoró: " + e.getMessage());
            }
        }
    }
}
