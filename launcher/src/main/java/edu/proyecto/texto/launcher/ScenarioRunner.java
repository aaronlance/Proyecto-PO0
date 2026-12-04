package edu.proyecto.texto.launcher;

import edu.proyecto.texto.api.ProcessingMode;
import edu.proyecto.texto.core.AdaptiveEngine;
import edu.proyecto.texto.core.Outcome;
import java.util.ArrayList;
import java.util.List;

/**
 * Los escenarios de demostración exigidos por la consigna. Cada paso devuelve su {@link Outcome}
 * para que las pruebas automáticas comprueben el cambio de componente.
 */
final class ScenarioRunner {

    static final String SHORT_TEXT =
            "El sistema adaptativo elige un componente distinto según la situación. "
            + "Hoy el texto es corto, así que no hace falta nada especial.";

    private static final String PARAGRAPH =
            "La adaptación automática permite que una aplicación cambie su comportamiento sin reiniciarse. "
            + "Cada decisión queda registrada, con su motivo y su duración, para poder auditarla después.\n";

    private final AdaptiveEngine engine;
    private final ConsoleReporter reporter;

    ScenarioRunner(AdaptiveEngine engine, ConsoleReporter reporter) {
        this.engine = engine;
        this.reporter = reporter;
    }

    static String largeText(int chars) {
        StringBuilder sb = new StringBuilder(chars + PARAGRAPH.length());
        while (sb.length() < chars) sb.append(PARAGRAPH);
        return sb.toString();
    }

    /** Ejecuta los cuatro escenarios y devuelve todos los resultados en orden. */
    List<Outcome> runAll() {
        List<Outcome> outcomes = new ArrayList<>();

        reporter.title("ESCENARIO 1 · Texto corto en modo normal  →  componente seguro (Java)");
        outcomes.add(step(SHORT_TEXT, ProcessingMode.NORMAL));

        reporter.title("ESCENARIO 2 · Texto grande (250 000 caracteres)  →  cambia al componente rápido (Java)");
        outcomes.add(step(largeText(250_000), ProcessingMode.NORMAL));

        reporter.title("ESCENARIO 3 · Modo precisión  →  cambia al componente preciso (Scala)");
        outcomes.add(step(SHORT_TEXT + "\n" + PARAGRAPH, ProcessingMode.PRECISION));

        reporter.title("ESCENARIO 4 · Componente experimental inestable  →  respaldo y cuarentena automática");
        for (int i = 1; i <= 3; i++) {
            reporter.line("  --- petición " + i + " de 3 (modo experimental) ---");
            outcomes.add(step(SHORT_TEXT, ProcessingMode.EXPERIMENTAL));
        }
        return outcomes;
    }

    private Outcome step(String text, ProcessingMode mode) {
        reporter.metrics(engine.monitor().snapshot());
        Outcome outcome = engine.process(text, mode);
        reporter.outcome(text.length(), outcome);
        return outcome;
    }
}
