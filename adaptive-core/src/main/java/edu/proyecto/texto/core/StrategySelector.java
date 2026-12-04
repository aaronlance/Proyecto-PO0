package edu.proyecto.texto.core;

import edu.proyecto.texto.api.Context;
import edu.proyecto.texto.api.Strategy;
import edu.proyecto.texto.api.TextAnalysis;
import edu.proyecto.texto.domain.Decision;
import edu.proyecto.texto.domain.rules.Proposal;
import edu.proyecto.texto.domain.rules.SelectionRule;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Selector adaptativo: recorre las reglas por prioridad y se queda con la primera propuesta válida.
 * Una propuesta se descarta si el componente no está registrado, está en cuarentena
 * (demasiados fallos seguidos) o no soporta el contexto.
 */
public final class StrategySelector {

    private final List<SelectionRule> rules;
    private final int maxFailureStreak;
    private final String fallbackId;

    public StrategySelector(List<SelectionRule> rules, int maxFailureStreak, String fallbackId) {
        this.rules = rules.stream().sorted(Comparator.comparingInt(SelectionRule::priority)).toList();
        this.maxFailureStreak = maxFailureStreak;
        this.fallbackId = fallbackId;
    }

    /** Reglas en orden de evaluación. */
    public List<SelectionRule> rules() { return rules; }

    public Decision select(Context context, PluginRegistry registry) {
        List<String> skipped = new ArrayList<>();
        for (SelectionRule rule : rules) {
            Optional<Proposal> proposal = rule.evaluate(context);
            if (proposal.isEmpty()) continue;

            String id = proposal.get().strategyId();
            Optional<Strategy<String, TextAnalysis>> strategy = registry.strategy(id);
            if (strategy.isEmpty()) {
                skipped.add(rule.name() + ": '" + id + "' no está disponible");
            } else if (context.metrics().failureStreak(id) >= maxFailureStreak) {
                skipped.add(rule.name() + ": '" + id + "' en cuarentena (" + context.metrics().failureStreak(id)
                        + " fallos seguidos)");
            } else if (!strategy.get().supports(context)) {
                skipped.add(rule.name() + ": '" + id + "' no soporta este contexto");
            } else {
                return new Decision(id, rule.name(), proposal.get().reason(), skipped);
            }
        }
        return new Decision(fallbackId, "Fallback", "ninguna regla aplicable: se usa el componente de respaldo", skipped);
    }
}
