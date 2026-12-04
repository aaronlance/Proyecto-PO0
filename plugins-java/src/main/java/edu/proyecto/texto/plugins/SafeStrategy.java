package edu.proyecto.texto.plugins;

import edu.proyecto.texto.api.AbstractTextStrategy;
import edu.proyecto.texto.api.PluginInfo;
import edu.proyecto.texto.api.TextAnalysis;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Componente seguro: tolera entradas nulas, elimina caracteres de control, limita el tamaño
 * máximo que procesa y documenta en {@code notes} todo lo que saneó. Es el respaldo (fallback) del sistema.
 */
@PluginInfo(id = "safe", description = "Análisis defensivo: sanea y limita la entrada", version = "1.0.0", language = "Java")
public class SafeStrategy extends AbstractTextStrategy {

    /** Máximo de caracteres que analiza; el resto se descarta. */
    public static final int MAX_CHARS = 1_000_000;

    private static final Pattern CONTROL = Pattern.compile("[\\p{Cc}&&[^\\p{javaWhitespace}]]");
    private static final Pattern WHITESPACE = Pattern.compile("\\p{javaWhitespace}+");
    private static final Pattern LINE_BREAK = Pattern.compile("\r\n|\r|\n");
    private static final Pattern SENTENCE_END = Pattern.compile("[.!?\u2026]+(?=\\p{javaWhitespace}|\\z)");

    public SafeStrategy() {
        super("safe");
    }

    @Override
    protected TextAnalysis analyze(String input) {
        List<String> notes = new ArrayList<>();
        String text = input;
        if (text == null) {
            text = "";
            notes.add("entrada nula tratada como texto vacío");
        }
        if (text.length() > MAX_CHARS) {
            text = text.substring(0, MAX_CHARS);
            notes.add("texto truncado a " + MAX_CHARS + " caracteres");
        }
        int before = text.length();
        text = CONTROL.matcher(text).replaceAll("");
        if (text.length() != before) {
            notes.add((before - text.length()) + " caracteres de control eliminados");
        }

        int words = text.isBlank() ? 0 : WHITESPACE.split(text.strip()).length;
        int lines = text.isEmpty() ? 0 : LINE_BREAK.split(text, -1).length;
        int sentences = 0;
        Matcher m = SENTENCE_END.matcher(text);
        while (m.find()) sentences++;
        if (sentences == 0 && words > 0) sentences = 1;

        if (notes.isEmpty()) notes.add("entrada limpia");
        return new TextAnalysis(text.length(), words, lines, sentences, List.of(), OptionalDouble.empty(), notes);
    }
}
