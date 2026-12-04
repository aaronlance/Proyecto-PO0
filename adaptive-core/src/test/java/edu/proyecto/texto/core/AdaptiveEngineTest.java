package edu.proyecto.texto.core;

import static org.junit.jupiter.api.Assertions.*;

import edu.proyecto.texto.api.ProcessingMode;
import edu.proyecto.texto.domain.ExecutionRecord;
import edu.proyecto.texto.domain.Thresholds;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Pruebas de integración del ciclo completo con los plugins reales (Java y Scala) cargados por Reflection. */
class AdaptiveEngineTest {

    private static final String SHORT = "Un texto corto. Muy corto.";
    private AdaptiveEngine engine;
    private final List<ExecutionRecord> saved = new ArrayList<>();

    private static AdaptiveConfig config(Thresholds t) {
        return new AdaptiveConfig(List.of(
                new AdaptiveConfig.PluginEntry("fast", "edu.proyecto.texto.plugins.FastStrategy"),
                new AdaptiveConfig.PluginEntry("safe", "edu.proyecto.texto.plugins.SafeStrategy"),
                new AdaptiveConfig.PluginEntry("precise", "edu.proyecto.texto.plugins.PreciseStrategy"),
                new AdaptiveConfig.PluginEntry("flaky", "edu.proyecto.texto.plugins.FlakyStrategy")),
                "safe", new AdaptiveConfig.Routing("precise", "fast", "flaky", "safe"), t);
    }

    @BeforeEach
    void crear() throws Exception {
        engine = AdaptiveEngine.create(config(new Thresholds(1000, 50, 5000, 2, 10)), new PluginLoader());
        engine.addListener(saved::add);
    }

    // ------------------------------------------------------- tres escenarios
    @Test
    void escenario1TextoCortoUsaElComponenteSeguro() {
        Outcome o = engine.process(SHORT, ProcessingMode.NORMAL);
        assertEquals("safe", o.finalStrategyId());
        assertEquals("Default", o.decision().ruleName());
        assertFalse(o.fallbackUsed());
    }

    @Test
    void escenario2TextoGrandeCambiaAlComponenteRapido() {
        Outcome o = engine.process("palabra ".repeat(500), ProcessingMode.NORMAL);
        assertEquals("fast", o.finalStrategyId());
        assertEquals("HighLoad", o.decision().ruleName());
    }

    @Test
    void escenario3ModoPrecisionCambiaAlComponenteScala() {
        Outcome o = engine.process(SHORT, ProcessingMode.PRECISION);
        assertEquals("precise", o.finalStrategyId());
        assertTrue(o.result().toOptional().orElseThrow().readability().isPresent());
    }

    @Test
    void escenario4ElPluginQueFallaActivaRespaldoYLuegoCuarentena() {
        Outcome first = engine.process(SHORT, ProcessingMode.EXPERIMENTAL);
        assertEquals("flaky", first.decision().strategyId());
        assertTrue(first.fallbackUsed());
        assertEquals("safe", first.finalStrategyId());
        assertTrue(first.result().isSuccess());
        assertEquals(2, first.attempts().size());

        engine.process(SHORT, ProcessingMode.EXPERIMENTAL);              // segundo fallo → racha = 2
        Outcome third = engine.process(SHORT, ProcessingMode.EXPERIMENTAL);
        assertEquals("safe", third.decision().strategyId());             // cambio automático
        assertFalse(third.fallbackUsed());
        assertTrue(third.decision().skipped().get(0).contains("cuarentena"));
    }

    // ---------------------------------------------------- reglas y métricas
    @Test
    void precisionConTextoQueNoCabeCaeALaReglaDeCarga() {
        Outcome o = engine.process("x ".repeat(3000), ProcessingMode.PRECISION);   // 6000 > 5000 y > 1000
        assertEquals("fast", o.finalStrategyId());
    }

    @Test
    void unaLatenciaAltaCambiaAlComponenteRapidoAunqueElTextoSeaCorto() {
        engine.monitor().preload(List.of(
                ExecutionRecord.now("safe", ProcessingMode.NORMAL, 10, 200.0, true, "lento", null),
                ExecutionRecord.now("safe", ProcessingMode.NORMAL, 10, 300.0, true, "lento", null)));
        Outcome o = engine.process(SHORT, ProcessingMode.NORMAL);
        assertEquals("fast", o.finalStrategyId());
        assertTrue(o.decision().reason().contains("latencia"));
    }

    @Test
    void elHistorialPersistidoReconstruyeLaCuarentenaAlReiniciar() {
        engine.monitor().preload(List.of(
                ExecutionRecord.now("flaky", ProcessingMode.EXPERIMENTAL, 1, 1, false, "x", "e"),
                ExecutionRecord.now("flaky", ProcessingMode.EXPERIMENTAL, 1, 1, false, "x", "e")));
        assertEquals("safe", engine.process(SHORT, ProcessingMode.EXPERIMENTAL).decision().strategyId());
    }

    // ------------------------------------------------------------ registro
    @Test
    void cadaIntentoSeNotificaAlosListenersConSuMotivo() {
        engine.process(SHORT, ProcessingMode.EXPERIMENTAL);
        assertEquals(2, saved.size());
        assertFalse(saved.get(0).ok());
        assertNotNull(saved.get(0).error());
        assertTrue(saved.get(1).ok());
        assertTrue(saved.get(1).reason().contains("respaldo"));
    }

    @Test
    void unListenerQueFallaNoRompeElProcesamiento() {
        engine.addListener(r -> { throw new IllegalStateException("base caída"); });
        assertTrue(engine.process(SHORT, ProcessingMode.NORMAL).result().isSuccess());
    }

    // ----------------------------------------------------------- validación
    @Test
    void textoNuloEsUnErrorDeUso() {
        assertThrows(IllegalArgumentException.class, () -> engine.process(null, ProcessingMode.NORMAL));
        assertThrows(NullPointerException.class, () -> engine.process("x", null));
    }

    @Test
    void sinElPluginDeRespaldoNoSeCreaElMotor() {
        AdaptiveConfig bad = new AdaptiveConfig(List.of(
                new AdaptiveConfig.PluginEntry("fast", "edu.proyecto.texto.plugins.FastStrategy"),
                new AdaptiveConfig.PluginEntry("safe", "no.existe.Plugin")),
                "safe", new AdaptiveConfig.Routing("fast", "fast", "fast", "safe"), null);
        PluginLoadException e = assertThrows(PluginLoadException.class, () -> AdaptiveEngine.create(bad, new PluginLoader()));
        assertTrue(e.getMessage().contains("safe"));
    }

    @Test
    void unPluginOpcionalRotoNoImpideArrancar() throws Exception {
        AdaptiveConfig cfg = new AdaptiveConfig(List.of(
                new AdaptiveConfig.PluginEntry("safe", "edu.proyecto.texto.plugins.SafeStrategy"),
                new AdaptiveConfig.PluginEntry("precise", "no.existe.Plugin")),
                "safe", new AdaptiveConfig.Routing("precise", "safe", "safe", "safe"), null);
        AdaptiveEngine e = AdaptiveEngine.create(cfg, new PluginLoader());
        assertEquals(1, e.registry().loadErrors().size());
        assertEquals("safe", e.process(SHORT, ProcessingMode.PRECISION).finalStrategyId());  // la regla apunta a uno ausente → cae
    }

    @Test
    void siElRespaldoTambienFallaElResultadoEsUnFalloSinExcepcion() {
        PluginRegistry registry = PluginRegistry.of(List.of(
                Fixtures.loaded(new Fixtures.Fake("a", true, true)),
                Fixtures.loaded(new Fixtures.Fake("b", true, true))));
        var selector = new StrategySelector(List.of(new edu.proyecto.texto.domain.rules.DefaultRule("a")), 2, "b");
        AdaptiveEngine e = new AdaptiveEngine(registry, selector, new MetricsMonitor(5), "b");
        Outcome o = e.process("x", ProcessingMode.NORMAL);
        assertFalse(o.result().isSuccess());
        assertTrue(o.fallbackUsed());
        assertEquals(2, o.attempts().size());
    }
}
