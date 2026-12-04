package edu.proyecto.texto.domain;

import static org.junit.jupiter.api.Assertions.*;

import edu.proyecto.texto.api.Context;
import edu.proyecto.texto.api.MetricsSnapshot;
import edu.proyecto.texto.api.ProcessingMode;
import edu.proyecto.texto.domain.rules.*;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RulesTest {

    private static Context ctx(int len, ProcessingMode mode, MetricsSnapshot m) {
        return new Context(len, mode, m);
    }

    @Test
    void precisionSoloAplicaEnModoPrecisionYDentroDelLimite() {
        SelectionRule r = new PrecisionModeRule("precise", 1000);
        assertTrue(r.evaluate(ctx(500, ProcessingMode.PRECISION, MetricsSnapshot.EMPTY)).isPresent());
        assertTrue(r.evaluate(ctx(5000, ProcessingMode.PRECISION, MetricsSnapshot.EMPTY)).isEmpty());
        assertTrue(r.evaluate(ctx(500, ProcessingMode.NORMAL, MetricsSnapshot.EMPTY)).isEmpty());
    }

    @Test
    void experimentalSoloAplicaEnModoExperimental() {
        SelectionRule r = new ExperimentalModeRule("flaky");
        assertEquals("flaky", r.evaluate(ctx(1, ProcessingMode.EXPERIMENTAL, MetricsSnapshot.EMPTY)).orElseThrow().strategyId());
        assertTrue(r.evaluate(ctx(1, ProcessingMode.NORMAL, MetricsSnapshot.EMPTY)).isEmpty());
    }

    @Test
    void cargaAltaPorTamano() {
        SelectionRule r = new HighLoadRule("fast", 100, 50);
        Proposal p = r.evaluate(ctx(101, ProcessingMode.NORMAL, MetricsSnapshot.EMPTY)).orElseThrow();
        assertEquals("fast", p.strategyId());
        assertTrue(p.reason().contains("texto grande"));
        assertTrue(r.evaluate(ctx(100, ProcessingMode.NORMAL, MetricsSnapshot.EMPTY)).isEmpty());
    }

    @Test
    void cargaAltaPorLatencia() {
        SelectionRule r = new HighLoadRule("fast", 100, 50);
        MetricsSnapshot slow = new MetricsSnapshot(80.0, 5, Map.of());
        Proposal p = r.evaluate(ctx(10, ProcessingMode.NORMAL, slow)).orElseThrow();
        assertTrue(p.reason().contains("latencia"));
        // sin muestras no se considera lento aunque el promedio fuera alto
        assertTrue(r.evaluate(ctx(10, ProcessingMode.NORMAL, new MetricsSnapshot(80.0, 0, Map.of()))).isEmpty());
        assertTrue(r.evaluate(ctx(10, ProcessingMode.NORMAL, new MetricsSnapshot(10.0, 5, Map.of()))).isEmpty());
    }

    @Test
    void reglaPorDefectoSiempreAplica() {
        assertTrue(new DefaultRule("safe").evaluate(ctx(0, ProcessingMode.NORMAL, MetricsSnapshot.EMPTY)).isPresent());
    }

    @Test
    void prioridadesDefinenElOrdenDeEvaluacion() {
        List<SelectionRule> sorted = List.<SelectionRule>of(new DefaultRule("s"), new HighLoadRule("f", 1, 1),
                new ExperimentalModeRule("x"), new PrecisionModeRule("p", 1))
                .stream().sorted(Comparator.comparingInt(SelectionRule::priority)).toList();
        assertEquals(List.of("PrecisionMode", "ExperimentalMode", "HighLoad", "Default"),
                sorted.stream().map(SelectionRule::name).toList());
        assertTrue(sorted.get(0).toString().contains("PrecisionMode"));
    }

    @Test
    void umbralesSeValidan() {
        assertThrows(IllegalArgumentException.class, () -> new Thresholds(0, 1, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Thresholds(1, 0, 1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Thresholds(1, 1, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Thresholds(1, 1, 1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new Thresholds(1, 1, 1, 1, 0));
        assertEquals(2, Thresholds.defaults().maxFailureStreak());
    }

    @Test
    void registroDeEjecucionYDecisionSonInmutables() {
        ExecutionRecord r = ExecutionRecord.now("fast", ProcessingMode.NORMAL, 10, 1.5, true, "motivo", null);
        assertNull(r.id());
        ExecutionRecord saved = r.withId(7);
        assertEquals(7L, saved.id());
        assertEquals(r.strategyId(), saved.strategyId());
        assertThrows(NullPointerException.class,
                () -> new ExecutionRecord(null, null, ProcessingMode.NORMAL, 1, 1, true, null, null, Instant.now()));
        assertThrows(UnsupportedOperationException.class,
                () -> new Decision("a", "r", "m", List.of()).skipped().add("x"));
    }
}
