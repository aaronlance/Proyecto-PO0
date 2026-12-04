package edu.proyecto.texto.core;

import static org.junit.jupiter.api.Assertions.*;

import edu.proyecto.texto.api.MetricsSnapshot;
import edu.proyecto.texto.api.ProcessingMode;
import edu.proyecto.texto.domain.ExecutionRecord;
import java.util.List;
import org.junit.jupiter.api.Test;

class MetricsMonitorTest {

    private static ExecutionRecord rec(String id, double ms, boolean ok) {
        return ExecutionRecord.now(id, ProcessingMode.NORMAL, 10, ms, ok, "r", ok ? null : "e");
    }

    @Test
    void sinHistorialElSnapshotEstaVacio() {
        MetricsSnapshot s = new MetricsMonitor(5).snapshot();
        assertEquals(0, s.sampleSize());
        assertEquals(0.0, s.avgLatencyMs());
    }

    @Test
    void calculaLaLatenciaMediaDeLaVentana() {
        MetricsMonitor m = new MetricsMonitor(3);
        m.record(rec("a", 100, true));   // saldrá de la ventana
        m.record(rec("a", 10, true));
        m.record(rec("a", 20, true));
        m.record(rec("a", 30, true));
        MetricsSnapshot s = m.snapshot();
        assertEquals(3, s.sampleSize());
        assertEquals(20.0, s.avgLatencyMs(), 1e-9);
    }

    @Test
    void lasRachasSonPorComponenteYSeReinicianConUnExito() {
        MetricsMonitor m = new MetricsMonitor(10);
        m.record(rec("flaky", 1, false));
        m.record(rec("safe", 1, true));      // un éxito de OTRO componente no reinicia la racha
        m.record(rec("flaky", 1, false));
        assertEquals(2, m.snapshot().failureStreak("flaky"));
        m.record(rec("flaky", 1, true));
        assertEquals(0, m.snapshot().failureStreak("flaky"));
        assertTrue(m.snapshot().failureStreaks().isEmpty());
    }

    @Test
    void preloadReconstruyeElEstadoDesdeElHistorial() {
        MetricsMonitor m = new MetricsMonitor(10);
        m.preload(List.of(rec("flaky", 1, false), rec("flaky", 1, false)));
        assertEquals(2, m.snapshot().failureStreak("flaky"));
        m.reset();
        assertEquals(0, m.snapshot().sampleSize());
    }

    @Test
    void ventanaInvalida() {
        assertThrows(IllegalArgumentException.class, () -> new MetricsMonitor(0));
    }

    @Test
    void esSeguroConVariosHilos() throws Exception {
        MetricsMonitor m = new MetricsMonitor(1000);
        Thread[] ts = new Thread[4];
        for (int i = 0; i < ts.length; i++) {
            ts[i] = new Thread(() -> { for (int k = 0; k < 200; k++) m.record(rec("a", 1, true)); });
            ts[i].start();
        }
        for (Thread t : ts) t.join();
        assertEquals(800, m.snapshot().sampleSize());
    }
}
