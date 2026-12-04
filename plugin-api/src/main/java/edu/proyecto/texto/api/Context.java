package edu.proyecto.texto.api;

import java.util.Objects;

/**
 * Situación en la que se decide qué componente usar: tamaño de la entrada, modo pedido y métricas recientes.
 *
 * @param textLength cantidad de caracteres de la entrada
 * @param mode       modo de procesamiento
 * @param metrics    métricas recientes del monitor
 */
public record Context(int textLength, ProcessingMode mode, MetricsSnapshot metrics) {

    public Context {
        if (textLength < 0) throw new IllegalArgumentException("Longitud negativa");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(metrics, "metrics");
    }

    /** Construye el contexto a partir del texto de entrada. */
    public static Context of(String text, ProcessingMode mode, MetricsSnapshot metrics) {
        return new Context(text == null ? 0 : text.length(), mode, metrics);
    }
}
