package edu.proyecto.texto.api;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.List;
import org.junit.jupiter.api.Test;

class ModelTest {

    @Test
    void modoSeInterpretaSinImportarMayusculasNiTildes() {
        assertEquals(ProcessingMode.PRECISION, ProcessingMode.parse(" Precisión "));
        assertEquals(ProcessingMode.NORMAL, ProcessingMode.parse("normal"));
        assertThrows(IllegalArgumentException.class, () -> ProcessingMode.parse("turbo"));
        assertThrows(IllegalArgumentException.class, () -> ProcessingMode.parse(null));
    }

    @Test
    void snapshotEsInmutableYDevuelveCeroSiNoHayRacha() {
        Map<String, Integer> original = new HashMap<>(Map.of("a", 2));
        MetricsSnapshot snap = new MetricsSnapshot(1.5, 3, original);
        original.put("b", 9);
        assertEquals(2, snap.failureStreak("a"));
        assertEquals(0, snap.failureStreak("b"));
        assertThrows(UnsupportedOperationException.class, () -> snap.failureStreaks().put("c", 1));
    }

    @Test
    void snapshotRechazaValoresNegativos() {
        assertThrows(IllegalArgumentException.class, () -> new MetricsSnapshot(-1, 0, Map.of()));
    }

    @Test
    void contextoValidaSusCampos() {
        assertThrows(IllegalArgumentException.class, () -> new Context(-1, ProcessingMode.NORMAL, MetricsSnapshot.EMPTY));
        assertThrows(NullPointerException.class, () -> new Context(1, null, MetricsSnapshot.EMPTY));
        assertEquals(5, Context.of("hola!", ProcessingMode.NORMAL, MetricsSnapshot.EMPTY).textLength());
        assertEquals(0, Context.of(null, ProcessingMode.NORMAL, MetricsSnapshot.EMPTY).textLength());
    }

    @Test
    void resumenDelAnalisisIncluyeTopYLegibilidad() {
        TextAnalysis a = new TextAnalysis(10, 2, 1, 1, List.of(new WordCount("hola", 2)), OptionalDouble.of(61.25), List.of());
        assertEquals("caracteres=10, palabras=2, lineas=1, oraciones=1, top=hola=2, legibilidad=61.3", a.summary());
    }
}
