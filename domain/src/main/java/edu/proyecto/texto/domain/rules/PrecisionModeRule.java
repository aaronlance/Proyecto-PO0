package edu.proyecto.texto.domain.rules;

import edu.proyecto.texto.api.Context;
import edu.proyecto.texto.api.ProcessingMode;

/** Si el usuario pidió precisión y el texto cabe, usa el componente más exacto. */
public final class PrecisionModeRule extends AbstractSelectionRule {

    private final int maxChars;

    public PrecisionModeRule(String target, int maxChars) {
        super("PrecisionMode", 10, target);
        this.maxChars = maxChars;
    }

    @Override
    protected boolean applies(Context c) {
        return c.mode() == ProcessingMode.PRECISION && c.textLength() <= maxChars;
    }

    @Override
    protected String explain(Context c) {
        return "modo precisión activado y el texto (" + c.textLength() + " car.) cabe en el límite de " + maxChars;
    }
}
