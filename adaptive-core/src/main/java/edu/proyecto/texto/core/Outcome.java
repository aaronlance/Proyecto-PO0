package edu.proyecto.texto.core;

import edu.proyecto.texto.api.Result;
import edu.proyecto.texto.api.TextAnalysis;
import edu.proyecto.texto.domain.Decision;
import edu.proyecto.texto.domain.ExecutionRecord;
import java.util.List;

/**
 * Resultado completo de procesar un texto: la decisión, el resultado final y todos los intentos.
 *
 * @param decision     lo que decidió el selector
 * @param result       resultado final (del componente elegido o del respaldo)
 * @param attempts     ejecuciones realizadas (1 o 2 si hubo respaldo)
 * @param fallbackUsed si hubo que recurrir al componente de respaldo
 */
public record Outcome(Decision decision, Result<TextAnalysis> result, List<ExecutionRecord> attempts, boolean fallbackUsed) {

    public Outcome {
        attempts = List.copyOf(attempts);
    }

    /** Componente que produjo el resultado final. */
    public String finalStrategyId() {
        return result.strategyId();
    }
}
