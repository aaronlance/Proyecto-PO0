package edu.proyecto.texto.api;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.OptionalDouble;
import org.junit.jupiter.api.Test;

class AbstractTextStrategyTest {

    /** Subclase mínima: cuenta caracteres y falla si el texto es "boom". */
    static class Demo extends AbstractTextStrategy {
        Demo() { super("demo"); }
        @Override protected TextAnalysis analyze(String input) {
            requireText(input);
            if (input.equals("boom")) throw new IllegalStateException("explotó");
            return new TextAnalysis(input.length(), 0, 0, 0, List.of(), OptionalDouble.empty(), List.of());
        }
    }

    @Test
    void ejecutaYMideElTiempo() {
        Result<TextAnalysis> r = new Demo().execute("hola");
        assertTrue(r.isSuccess());
        assertEquals(4, r.toOptional().orElseThrow().chars());
        assertTrue(r.elapsedNanos() >= 0);
    }

    @Test
    void conviertaExcepcionesEnFallo() {
        Result<TextAnalysis> r = new Demo().execute("boom");
        assertInstanceOf(Result.Failure.class, r);
        assertTrue(((Result.Failure<TextAnalysis>) r).error().contains("explotó"));
    }

    @Test
    void textoNuloEsUnFalloNoUnaExcepcion() {
        assertFalse(new Demo().execute(null).isSuccess());
    }

    @Test
    void porDefectoSoportaCualquierContexto() {
        assertTrue(new Demo().supports(Context.of("x", ProcessingMode.NORMAL, MetricsSnapshot.EMPTY)));
        assertEquals("demo", new Demo().id());
    }

    @Test
    void idInvalidoSeRechaza() {
        assertThrows(IllegalArgumentException.class, () -> new AbstractTextStrategy(" ") {
            @Override protected TextAnalysis analyze(String input) { return null; }
        });
    }
}
