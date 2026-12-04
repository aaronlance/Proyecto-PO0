package edu.proyecto.texto.domain.rules;

import edu.proyecto.texto.api.Context;
import java.util.Locale;

/**
 * Regla de carga: si el texto es grande o la latencia reciente es alta, usa el componente rápido.
 * Combina dos métricas: tamaño de la entrada y latencia media.
 */
public final class HighLoadRule extends AbstractSelectionRule {

    private final int largeTextChars;
    private final double highLatencyMs;

    public HighLoadRule(String target, int largeTextChars, double highLatencyMs) {
        super("HighLoad", 30, target);
        this.largeTextChars = largeTextChars;
        this.highLatencyMs = highLatencyMs;
    }

    private boolean largeText(Context c) {
        return c.textLength() > largeTextChars;
    }

    private boolean slowSystem(Context c) {
        return c.metrics().sampleSize() > 0 && c.metrics().avgLatencyMs() > highLatencyMs;
    }

    @Override
    protected boolean applies(Context c) {
        return largeText(c) || slowSystem(c);
    }

    @Override
    protected String explain(Context c) {
        if (largeText(c)) {
            return "texto grande (" + c.textLength() + " car. > " + largeTextChars + "): se prioriza la velocidad";
        }
        return String.format(Locale.ROOT, "latencia media %.1f ms > %.1f ms: se prioriza la velocidad",
                c.metrics().avgLatencyMs(), highLatencyMs);
    }
}
