package edu.proyecto.texto.core;

import edu.proyecto.texto.api.MetricsSnapshot;
import edu.proyecto.texto.domain.ExecutionRecord;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Monitor: mide el comportamiento reciente del sistema (latencia media y rachas de fallos por componente)
 * sobre una ventana deslizante. Es seguro para varios hilos.
 */
public final class MetricsMonitor {

    private final int windowSize;
    private final Deque<ExecutionRecord> window = new ArrayDeque<>();
    private final Map<String, Integer> failureStreaks = new HashMap<>();

    public MetricsMonitor(int windowSize) {
        if (windowSize <= 0) throw new IllegalArgumentException("windowSize debe ser > 0");
        this.windowSize = windowSize;
    }

    /** Registra una ejecución y actualiza ventana y rachas. */
    public synchronized void record(ExecutionRecord r) {
        window.addLast(r);
        while (window.size() > windowSize) window.removeFirst();
        if (r.ok()) {
            failureStreaks.remove(r.strategyId());
        } else {
            failureStreaks.merge(r.strategyId(), 1, Integer::sum);
        }
    }

    /** Reconstruye el estado desde un historial (del más antiguo al más reciente), por ejemplo el de la base de datos. */
    public synchronized void preload(Collection<ExecutionRecord> oldestFirst) {
        oldestFirst.forEach(this::record);
    }

    /** Foto inmutable de las métricas actuales. */
    public synchronized MetricsSnapshot snapshot() {
        double avg = window.stream().mapToDouble(ExecutionRecord::elapsedMs).average().orElse(0);
        Map<String, Integer> streaks = failureStreaks.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        return new MetricsSnapshot(avg, window.size(), streaks);
    }

    public synchronized void reset() {
        window.clear();
        failureStreaks.clear();
    }
}
