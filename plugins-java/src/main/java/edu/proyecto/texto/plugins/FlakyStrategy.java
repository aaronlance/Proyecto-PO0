package edu.proyecto.texto.plugins;

import edu.proyecto.texto.api.AbstractTextStrategy;
import edu.proyecto.texto.api.Context;
import edu.proyecto.texto.api.PluginInfo;
import edu.proyecto.texto.api.ProcessingMode;
import edu.proyecto.texto.api.TextAnalysis;

/**
 * Componente experimental que siempre falla. Existe para demostrar la resiliencia:
 * fallback inmediato, registro del fallo y cuarentena tras fallos consecutivos.
 */
@PluginInfo(id = "flaky", description = "Experimental inestable (falla siempre) para probar el fallback", version = "0.1.0", language = "Java")
public class FlakyStrategy extends AbstractTextStrategy {

    public FlakyStrategy() {
        super("flaky");
    }

    /** Solo se ofrece en modo experimental. */
    @Override
    public boolean supports(Context context) {
        return context.mode() == ProcessingMode.EXPERIMENTAL;
    }

    @Override
    protected TextAnalysis analyze(String input) {
        throw new IllegalStateException("módulo experimental no disponible");
    }
}
