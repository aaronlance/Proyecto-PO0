package edu.proyecto.texto.domain;

import java.util.List;

/**
 * Decisión del selector: qué componente se eligió y por qué.
 *
 * @param strategyId componente elegido
 * @param ruleName   regla que lo propuso
 * @param reason     explicación legible
 * @param skipped    propuestas descartadas antes (cuarentena, no soportado, no registrado)
 */
public record Decision(String strategyId, String ruleName, String reason, List<String> skipped) {
    public Decision {
        skipped = List.copyOf(skipped);
    }
}
