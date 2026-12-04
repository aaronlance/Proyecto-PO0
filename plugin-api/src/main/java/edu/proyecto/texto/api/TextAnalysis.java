package edu.proyecto.texto.api;

import java.util.List;
import java.util.OptionalDouble;

/**
 * Salida común de todos los componentes de análisis de texto.
 *
 * <p>Todos deben coincidir en {@code chars}, {@code words}, {@code lines} y {@code sentences};
 * lo que cambia entre componentes es el costo y la profundidad del análisis.</p>
 *
 * @param chars       longitud del texto
 * @param words       palabras (secuencias separadas por espacios en blanco)
 * @param lines       líneas (separadas por \n, \r\n o \r)
 * @param sentences   oraciones (grupos de . ! ? … seguidos de espacio o fin de texto)
 * @param topWords    palabras más frecuentes (vacío si el componente no las calcula)
 * @param readability índice de legibilidad Fernández-Huerta, si el componente lo calcula
 * @param notes       observaciones del componente (truncados, saneamientos, nivel de lectura...)
 */
public record TextAnalysis(int chars, int words, int lines, int sentences,
                           List<WordCount> topWords, OptionalDouble readability, List<String> notes) {

    public TextAnalysis {
        topWords = List.copyOf(topWords);
        notes = List.copyOf(notes);
    }

    /** Resumen de una línea para consola. */
    public String summary() {
        StringBuilder sb = new StringBuilder()
                .append("caracteres=").append(chars)
                .append(", palabras=").append(words)
                .append(", lineas=").append(lines)
                .append(", oraciones=").append(sentences);
        if (!topWords.isEmpty()) {
            sb.append(", top=").append(topWords.stream()
                    .map(w -> w.word() + "=" + w.count())
                    .reduce((a, b) -> a + " " + b).orElse(""));
        }
        readability.ifPresent(r -> sb.append(String.format(java.util.Locale.ROOT, ", legibilidad=%.1f", r)));
        return sb.toString();
    }
}
