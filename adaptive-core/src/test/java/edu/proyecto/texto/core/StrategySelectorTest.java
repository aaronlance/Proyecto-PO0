package edu.proyecto.texto.core;

import static org.junit.jupiter.api.Assertions.*;

import edu.proyecto.texto.api.Context;
import edu.proyecto.texto.api.MetricsSnapshot;
import edu.proyecto.texto.api.ProcessingMode;
import edu.proyecto.texto.core.Fixtures.Fake;
import edu.proyecto.texto.domain.Decision;
import edu.proyecto.texto.domain.rules.*;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StrategySelectorTest {

    private final PluginRegistry registry = PluginRegistry.of(List.of(
            Fixtures.loaded(new Fake("fast", true, false)),
            Fixtures.loaded(new Fake("safe", true, false)),
            Fixtures.loaded(new Fake("precise", true, false)),
            Fixtures.loaded(new Fake("picky", false, false))));

    private StrategySelector selector(SelectionRule... rules) {
        return new StrategySelector(List.of(rules), 2, "safe");
    }

    private static Context ctx(int len, ProcessingMode mode, MetricsSnapshot m) {
        return new Context(len, mode, m);
    }

    @Test
    void evaluaLasReglasPorPrioridadAunqueSePasenDesordenadas() {
        StrategySelector s = selector(new DefaultRule("safe"), new PrecisionModeRule("precise", 1000));
        assertEquals("PrecisionMode", s.rules().get(0).name());
        assertEquals("precise", s.select(ctx(10, ProcessingMode.PRECISION, MetricsSnapshot.EMPTY), registry).strategyId());
    }

    @Test
    void sinReglaEspecialLlegaAlPorDefecto() {
        Decision d = selector(new PrecisionModeRule("precise", 1000), new DefaultRule("safe"))
                .select(ctx(10, ProcessingMode.NORMAL, MetricsSnapshot.EMPTY), registry);
        assertEquals("safe", d.strategyId());
        assertEquals("Default", d.ruleName());
        assertTrue(d.skipped().isEmpty());
    }

    @Test
    void descartaUnComponenteEnCuarentena() {
        MetricsSnapshot quarantined = new MetricsSnapshot(1, 2, Map.of("precise", 2));
        Decision d = selector(new PrecisionModeRule("precise", 1000), new DefaultRule("safe"))
                .select(ctx(10, ProcessingMode.PRECISION, quarantined), registry);
        assertEquals("safe", d.strategyId());
        assertEquals(1, d.skipped().size());
        assertTrue(d.skipped().get(0).contains("cuarentena"));
    }

    @Test
    void unaRachaMenorAlLimiteNoEnviaACuarentena() {
        MetricsSnapshot one = new MetricsSnapshot(1, 1, Map.of("precise", 1));
        assertEquals("precise", selector(new PrecisionModeRule("precise", 1000), new DefaultRule("safe"))
                .select(ctx(10, ProcessingMode.PRECISION, one), registry).strategyId());
    }

    @Test
    void descartaUnComponenteQueNoSoportaElContexto() {
        Decision d = selector(new DefaultRule("picky")).select(ctx(1, ProcessingMode.NORMAL, MetricsSnapshot.EMPTY), registry);
        assertEquals("safe", d.strategyId());                 // cae al respaldo
        assertEquals("Fallback", d.ruleName());
        assertTrue(d.skipped().get(0).contains("no soporta"));
    }

    @Test
    void descartaUnComponenteNoRegistrado() {
        Decision d = selector(new ExperimentalModeRule("fantasma"), new DefaultRule("safe"))
                .select(ctx(1, ProcessingMode.EXPERIMENTAL, MetricsSnapshot.EMPTY), registry);
        assertEquals("safe", d.strategyId());
        assertTrue(d.skipped().get(0).contains("no está disponible"));
    }

    @Test
    void textoGrandeElijeElComponenteRapido() {
        Decision d = selector(new HighLoadRule("fast", 100, 50), new DefaultRule("safe"))
                .select(ctx(500, ProcessingMode.NORMAL, MetricsSnapshot.EMPTY), registry);
        assertEquals("fast", d.strategyId());
    }
}
