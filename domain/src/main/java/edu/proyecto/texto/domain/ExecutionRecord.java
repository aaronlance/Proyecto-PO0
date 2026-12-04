package edu.proyecto.texto.domain;

import edu.proyecto.texto.api.ProcessingMode;
import java.time.Instant;
import java.util.Objects;

/**
 * Entidad persistente: una ejecución de un componente (qué se usó, por qué y cómo le fue).
 *
 * @param id         clave primaria; {@code null} mientras no se haya guardado
 * @param strategyId componente ejecutado
 * @param mode       modo pedido
 * @param textLength tamaño de la entrada
 * @param elapsedMs  duración en ms
 * @param ok         si terminó bien
 * @param reason     motivo de la elección (regla que decidió)
 * @param error      mensaje de error, si falló
 * @param createdAt  momento de la ejecución
 */
public record ExecutionRecord(Long id, String strategyId, ProcessingMode mode, int textLength,
                              double elapsedMs, boolean ok, String reason, String error, Instant createdAt) {

    public ExecutionRecord {
        Objects.requireNonNull(strategyId, "strategyId");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    /** Registro nuevo (sin id) con la hora actual. */
    public static ExecutionRecord now(String strategyId, ProcessingMode mode, int textLength,
                                      double elapsedMs, boolean ok, String reason, String error) {
        return new ExecutionRecord(null, strategyId, mode, textLength, elapsedMs, ok, reason, error, Instant.now());
    }

    public ExecutionRecord withId(long newId) {
        return new ExecutionRecord(newId, strategyId, mode, textLength, elapsedMs, ok, reason, error, createdAt);
    }
}
