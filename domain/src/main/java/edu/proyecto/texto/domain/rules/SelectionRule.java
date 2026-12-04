package edu.proyecto.texto.domain.rules;

import edu.proyecto.texto.api.Context;
import java.util.Optional;

/** Regla de adaptación: mira el contexto y, si aplica, propone un componente. */
public interface SelectionRule {

    /** Nombre corto de la regla (aparece en el registro de decisiones). */
    String name();

    /** Prioridad: la de número menor se evalúa primero. */
    int priority();

    /** Propuesta para este contexto, o vacío si la regla no aplica. */
    Optional<Proposal> evaluate(Context context);
}
