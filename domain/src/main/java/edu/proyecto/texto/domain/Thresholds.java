package edu.proyecto.texto.domain;

/**
 * Umbrales que gobiernan las reglas de adaptación (se leen de la configuración JSON).
 *
 * @param largeTextChars   textos con más caracteres se consideran "grandes" → componente rápido
 * @param highLatencyMs    latencia media (ms) a partir de la cual el sistema está "lento" → componente rápido
 * @param maxPreciseChars  máximo de caracteres que el modo precisión acepta
 * @param maxFailureStreak fallos consecutivos que ponen a un componente en cuarentena
 * @param windowSize       ejecuciones recientes que recuerda el monitor
 */
public record Thresholds(int largeTextChars, double highLatencyMs, int maxPreciseChars,
                         int maxFailureStreak, int windowSize) {

    public Thresholds {
        if (largeTextChars <= 0) throw new IllegalArgumentException("largeTextChars debe ser > 0");
        if (highLatencyMs <= 0) throw new IllegalArgumentException("highLatencyMs debe ser > 0");
        if (maxPreciseChars <= 0) throw new IllegalArgumentException("maxPreciseChars debe ser > 0");
        if (maxFailureStreak <= 0) throw new IllegalArgumentException("maxFailureStreak debe ser > 0");
        if (windowSize <= 0) throw new IllegalArgumentException("windowSize debe ser > 0");
    }

    public static Thresholds defaults() {
        return new Thresholds(100_000, 50.0, 500_000, 2, 10);
    }
}
