package edu.proyecto.texto.api;

import java.util.Map;

/**
 * Foto inmutable de las métricas recientes del sistema.
 *
 * @param avgLatencyMs   latencia media (ms) de las últimas ejecuciones
 * @param sampleSize     cantidad de ejecuciones consideradas
 * @param failureStreaks fallos consecutivos por componente (id → racha)
 */
public record MetricsSnapshot(double avgLatencyMs, int sampleSize, Map<String, Integer> failureStreaks) {

    /** Snapshot sin historial. */
    public static final MetricsSnapshot EMPTY = new MetricsSnapshot(0, 0, Map.of());

    public MetricsSnapshot {
        if (avgLatencyMs < 0 || sampleSize < 0) throw new IllegalArgumentException("Métricas negativas");
        failureStreaks = Map.copyOf(failureStreaks);
    }

    /** Racha de fallos consecutivos de un componente (0 si no hay datos). */
    public int failureStreak(String strategyId) {
        return failureStreaks.getOrDefault(strategyId, 0);
    }
}
