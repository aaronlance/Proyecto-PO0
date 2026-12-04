package edu.proyecto.texto.plugins;

import static org.junit.jupiter.api.Assertions.*;

import edu.proyecto.texto.api.*;
import org.junit.jupiter.api.Test;

class JavaStrategiesTest {

    private static TextAnalysis ok(Strategy<String, TextAnalysis> s, String text) {
        return s.execute(text).toOptional().orElseThrow();
    }

    @Test
    void fastCuentaPalabrasLineasYOraciones() {
        TextAnalysis a = ok(new FastStrategy(), "Hola mundo. Adiós!\nSegunda línea");
        assertEquals(5, a.words());
        assertEquals(2, a.lines());
        assertEquals(2, a.sentences());
        assertTrue(a.topWords().isEmpty());
        assertTrue(a.readability().isEmpty());
    }

    @Test
    void fastTextoVacioDaCero() {
        TextAnalysis a = ok(new FastStrategy(), "");
        assertEquals(0, a.words());
        assertEquals(0, a.lines());
        assertEquals(0, a.sentences());
    }

    @Test
    void fastFallaConTextoNulo() {
        assertInstanceOf(Result.Failure.class, new FastStrategy().execute(null));
    }

    @Test
    void safeToleraNuloYLoDocumenta() {
        TextAnalysis a = ok(new SafeStrategy(), null);
        assertEquals(0, a.words());
        assertTrue(a.notes().stream().anyMatch(n -> n.contains("nula")));
    }

    @Test
    void safeEliminaCaracteresDeControl() {
        TextAnalysis a = ok(new SafeStrategy(), "ho\u0000la\u0007 mundo");
        assertEquals(2, a.words());
        assertEquals("hola mundo".length(), a.chars());
        assertTrue(a.notes().stream().anyMatch(n -> n.contains("control")));
    }

    @Test
    void safeTruncaTextosEnormes() {
        String big = "a ".repeat(SafeStrategy.MAX_CHARS); // 2 * MAX_CHARS
        TextAnalysis a = ok(new SafeStrategy(), big);
        assertEquals(SafeStrategy.MAX_CHARS, a.chars());
        assertTrue(a.notes().stream().anyMatch(n -> n.contains("truncado")));
    }

    @Test
    void safeEntradaLimpiaLoIndica() {
        assertTrue(ok(new SafeStrategy(), "texto normal").notes().contains("entrada limpia"));
    }

    @Test
    void flakyFallaSiempreYSoloSeOfreceEnModoExperimental() {
        FlakyStrategy f = new FlakyStrategy();
        assertFalse(f.execute("x").isSuccess());
        assertTrue(f.supports(Context.of("x", ProcessingMode.EXPERIMENTAL, MetricsSnapshot.EMPTY)));
        assertFalse(f.supports(Context.of("x", ProcessingMode.NORMAL, MetricsSnapshot.EMPTY)));
    }

    @Test
    void cadaPluginTieneSuAnotacionConElMismoId() {
        for (Class<?> c : new Class<?>[]{FastStrategy.class, SafeStrategy.class, FlakyStrategy.class}) {
            PluginInfo info = c.getAnnotation(PluginInfo.class);
            assertNotNull(info, c.getSimpleName());
            assertEquals("Java", info.language());
        }
    }
}
