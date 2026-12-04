package edu.proyecto.texto.plugins;

import edu.proyecto.texto.api.AbstractTextStrategy;
import edu.proyecto.texto.api.PluginInfo;
import edu.proyecto.texto.api.TextAnalysis;
import java.util.List;
import java.util.OptionalDouble;

/**
 * Componente rápido: una sola pasada por los caracteres, sin expresiones regulares ni colecciones.
 * Calcula únicamente los contadores básicos.
 */
@PluginInfo(id = "fast", description = "Contadores básicos en una sola pasada O(n)", version = "1.1.0", language = "Java")
public class FastStrategy extends AbstractTextStrategy {

    public FastStrategy() {
        super("fast");
    }

    private static boolean isTerminator(char c) {
        return c == '.' || c == '!' || c == '?' || c == '\u2026';
    }

    @Override
    protected TextAnalysis analyze(String input) {
        String text = requireText(input);
        int n = text.length();
        int words = 0;
        int lines = n == 0 ? 0 : 1;
        int sentences = 0;
        boolean inWord = false;
        boolean inTerminator = false;

        for (int i = 0; i < n; i++) {
            char c = text.charAt(i);
            boolean space = Character.isWhitespace(c);

            if (c == '\n') {
                lines++;
            } else if (c == '\r' && !(i + 1 < n && text.charAt(i + 1) == '\n')) {
                lines++;
            }

            if (space) {
                inWord = false;
            } else if (!inWord) {
                inWord = true;
                words++;
            }

            if (isTerminator(c)) {
                inTerminator = true;
            } else {
                if (inTerminator && space) sentences++;
                inTerminator = false;
            }
        }
        if (inTerminator) sentences++;
        if (sentences == 0 && words > 0) sentences = 1;

        return new TextAnalysis(n, words, lines, sentences, List.of(), OptionalDouble.empty(),
                List.of("modo rápido: una sola pasada"));
    }
}
