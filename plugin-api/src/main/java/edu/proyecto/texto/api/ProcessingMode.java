package edu.proyecto.texto.api;

import java.util.Locale;

/** Modo de operación pedido por el usuario. */
public enum ProcessingMode {
    /** Uso normal: el sistema decide según las métricas. */
    NORMAL,
    /** El usuario prioriza la exactitud sobre la velocidad. */
    PRECISION,
    /** Habilita componentes experimentales (que pueden fallar). */
    EXPERIMENTAL;

    /** Convierte texto libre ("precision", "PRECISIÓN"...) en un modo; lanza IllegalArgumentException si no existe. */
    public static ProcessingMode parse(String value) {
        if (value == null) throw new IllegalArgumentException("Modo nulo");
        String v = value.trim().toUpperCase(Locale.ROOT).replace("Ó", "O");
        try {
            return valueOf(v);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Modo desconocido: '" + value + "' (use normal, precision o experimental)");
        }
    }
}
