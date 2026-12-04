package edu.proyecto.texto.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.proyecto.texto.api.Strategy;
import edu.proyecto.texto.api.TextAnalysis;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Prueba diferencial del contrato: los tres componentes (dos Java y uno Scala, con algoritmos distintos)
 * deben coincidir en los contadores básicos. Garantiza que son realmente intercambiables.
 */
class ContractAgreementTest {

    private static final PluginLoader LOADER = new PluginLoader();

    private static Strategy<String, TextAnalysis> plugin(String id, String cls) {
        try {
            return LOADER.load(id, "edu.proyecto.texto.plugins." + cls).strategy();
        } catch (PluginLoadException e) {
            throw new IllegalStateException(e);
        }
    }

    private static final List<Strategy<String, TextAnalysis>> ALL = List.of(
            plugin("fast", "FastStrategy"), plugin("safe", "SafeStrategy"), plugin("precise", "PreciseStrategy"));

    static Stream<String> texts() {
        List<String> t = new ArrayList<>(List.of(
                "", " ", "\n", "hola", "Hola mundo.", "Hola... mundo! ¿Qué tal?", "a\r\nb\rc\nd", "línea\n",
                "3.14 y 2.5 son números", "  espacios   múltiples\t\ttabs ", "Fin.", "¿Funciona? ¡Sí! Claro...",
                "texto sin puntuación final", "NBSP\u00A0entre palabras", "emoji 😀 y acentos áéíóú ñ", "…", "..", ". ",
                "a. b. c.", "Línea uno.\r\nLínea dos.\r\n", "\n\n\n", "uno\u2028dos"));
        Random rnd = new Random(42);
        String alphabet = "ab .!?…\n\r\t\u00A0";
        for (int i = 0; i < 300; i++) {
            StringBuilder sb = new StringBuilder();
            int len = rnd.nextInt(40);
            for (int k = 0; k < len; k++) sb.append(alphabet.charAt(rnd.nextInt(alphabet.length())));
            t.add(sb.toString());
        }
        return t.stream();
    }

    @ParameterizedTest
    @MethodSource("texts")
    void losTresComponentesCoincidenEnLosContadoresBasicos(String text) {
        TextAnalysis reference = ALL.get(0).execute(text).toOptional().orElseThrow();
        for (Strategy<String, TextAnalysis> s : ALL.subList(1, ALL.size())) {
            TextAnalysis other = s.execute(text).toOptional().orElseThrow();
            String ctx = "'" + text.replace("\n", "\\n").replace("\r", "\\r") + "' con " + s.id();
            assertEquals(reference.chars(), other.chars(), "chars " + ctx);
            assertEquals(reference.words(), other.words(), "words " + ctx);
            assertEquals(reference.lines(), other.lines(), "lines " + ctx);
            assertEquals(reference.sentences(), other.sentences(), "sentences " + ctx);
        }
    }

    @Test
    void todosDevuelvenElMismoTipoDeSalida() {
        for (Strategy<String, TextAnalysis> s : ALL) {
            assertEquals(TextAnalysis.class, s.execute("hola").toOptional().orElseThrow().getClass());
        }
    }
}
