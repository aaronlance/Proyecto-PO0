package edu.proyecto.texto.domain.rules;

import edu.proyecto.texto.api.Context;

/** Regla de último recurso: siempre aplica y apunta al componente equilibrado. */
public final class DefaultRule extends AbstractSelectionRule {

    public DefaultRule(String target) {
        super("Default", 100, target);
    }

    @Override
    protected boolean applies(Context c) {
        return true;
    }

    @Override
    protected String explain(Context c) {
        return "condiciones normales: componente por defecto";
    }
}
