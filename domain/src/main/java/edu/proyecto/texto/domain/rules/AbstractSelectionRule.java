package edu.proyecto.texto.domain.rules;

import edu.proyecto.texto.api.Context;
import java.util.Optional;

/**
 * Base de las reglas (Template Method): {@link #evaluate} es común; cada regla define
 * cuándo aplica y cómo explica su decisión.
 */
public abstract class AbstractSelectionRule implements SelectionRule {

    private final String name;
    private final int priority;
    private final String targetStrategyId;

    protected AbstractSelectionRule(String name, int priority, String targetStrategyId) {
        this.name = name;
        this.priority = priority;
        this.targetStrategyId = targetStrategyId;
    }

    @Override public final String name() { return name; }

    @Override public final int priority() { return priority; }

    /** Componente al que apunta la regla. */
    public final String targetStrategyId() { return targetStrategyId; }

    @Override
    public final Optional<Proposal> evaluate(Context context) {
        return applies(context)
                ? Optional.of(new Proposal(targetStrategyId, explain(context)))
                : Optional.empty();
    }

    /** ¿La regla aplica a este contexto? */
    protected abstract boolean applies(Context context);

    /** Motivo legible de la decisión. */
    protected abstract String explain(Context context);

    @Override
    public String toString() {
        return name + "[p=" + priority + " → " + targetStrategyId + "]";
    }
}
