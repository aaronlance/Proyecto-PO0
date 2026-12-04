package edu.proyecto.texto.domain.rules;

import edu.proyecto.texto.api.Context;
import edu.proyecto.texto.api.ProcessingMode;

/** En modo experimental prueba el componente experimental (puede fallar; hay respaldo). */
public final class ExperimentalModeRule extends AbstractSelectionRule {

    public ExperimentalModeRule(String target) {
        super("ExperimentalMode", 20, target);
    }

    @Override
    protected boolean applies(Context c) {
        return c.mode() == ProcessingMode.EXPERIMENTAL;
    }

    @Override
    protected String explain(Context c) {
        return "modo experimental activado: se prueba el componente experimental";
    }
}
