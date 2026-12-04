package edu.proyecto.texto.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AdaptiveConfigTest {

    private static final String VALID = """
            { "plugins": [ {"id":"safe","className":"edu.proyecto.texto.plugins.SafeStrategy"} ],
              "fallbackStrategy": "safe",
              "routing": {"precision":"safe","large":"safe","experimental":"safe","defaultStrategy":"safe"},
              "thresholds": {"largeTextChars":10,"highLatencyMs":5.5,"maxPreciseChars":20,"maxFailureStreak":3,"windowSize":4} }
            """;

    private static AdaptiveConfig parse(String json) throws ConfigException {
        return AdaptiveConfig.read(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void leeUnaConfiguracionValida() throws Exception {
        AdaptiveConfig c = parse(VALID);
        assertEquals("safe", c.fallbackStrategy());
        assertEquals(3, c.thresholds().maxFailureStreak());
        assertEquals(5.5, c.thresholds().highLatencyMs());
        assertEquals(java.util.List.of("safe"), c.routedIds());
    }

    @Test
    void sinThresholdsUsaLosPorDefecto() throws Exception {
        AdaptiveConfig c = parse("""
                { "plugins": [ {"id":"safe","className":"edu.proyecto.texto.plugins.SafeStrategy"} ],
                  "fallbackStrategy": "safe",
                  "routing": {"precision":"safe","large":"safe","experimental":"safe","defaultStrategy":"safe"} }
                """);
        assertEquals(100_000, c.thresholds().largeTextChars());
    }

    @Test
    void umbralInvalidoDaUnErrorClaro() {
        ConfigException e = assertThrows(ConfigException.class, () -> parse(VALID.replace("\"windowSize\":4", "\"windowSize\":0")));
        assertTrue(e.getMessage().contains("windowSize"));
    }

    @Test
    void jsonMalformado() {
        assertThrows(ConfigException.class, () -> parse("{ esto no es json"));
    }

    @Test
    void campoDesconocidoSeRechaza() {
        assertThrows(ConfigException.class, () -> parse(VALID.replace("\"fallbackStrategy\"", "\"fallbak\"")));
    }

    @Test
    void faltanPlugins() {
        assertThrows(ConfigException.class, () -> parse("""
                { "plugins": [], "fallbackStrategy":"safe", "routing": {"precision":"a","large":"a","experimental":"a","defaultStrategy":"a"} }"""));
    }

    @Test
    void leeDesdeArchivoYRecursoInexistente(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("c.json");
        Files.writeString(f, VALID);
        assertEquals("safe", AdaptiveConfig.fromFile(f).fallbackStrategy());
        assertThrows(ConfigException.class, () -> AdaptiveConfig.fromFile(dir.resolve("nada.json")));
        assertThrows(ConfigException.class, () -> AdaptiveConfig.fromResource("no-existe.json"));
    }
}
