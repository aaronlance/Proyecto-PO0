package edu.proyecto.texto.launcher;

import edu.proyecto.texto.api.MetricsSnapshot;
import edu.proyecto.texto.api.Result;
import edu.proyecto.texto.api.TextAnalysis;
import edu.proyecto.texto.core.LoadedPlugin;
import edu.proyecto.texto.core.Outcome;
import edu.proyecto.texto.domain.ExecutionRecord;
import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Presentación en consola (separada de la lógica: el núcleo no imprime nada). */
final class ConsoleReporter {

    private final PrintStream out;

    ConsoleReporter(PrintStream out) {
        this.out = out;
    }

    void title(String text) {
        out.println();
        out.println("=".repeat(78));
        out.println(" " + text);
        out.println("=".repeat(78));
    }

    void metrics(MetricsSnapshot m) {
        out.printf(Locale.ROOT, "  Monitor   : latencia media %.3f ms (%d ejecuciones), rachas de fallo %s%n",
                m.avgLatencyMs(), m.sampleSize(), m.failureStreaks().isEmpty() ? "ninguna" : m.failureStreaks());
    }

    void outcome(int textLength, Outcome o) {
        out.println("  Entrada   : " + textLength + " caracteres");
        out.println("  Decisión  : " + o.decision().strategyId() + "  ← regla " + o.decision().ruleName());
        out.println("  Motivo    : " + o.decision().reason());
        o.decision().skipped().forEach(s -> out.println("  Descartado: " + s));
        for (ExecutionRecord a : o.attempts()) {
            out.printf(Locale.ROOT, "  Intento   : %-8s %s en %.3f ms%s%n", a.strategyId(),
                    a.ok() ? "OK   " : "FALLÓ", a.elapsedMs(), a.ok() ? "" : "  (" + a.error() + ")");
        }
        if (o.fallbackUsed()) out.println("  Respaldo  : se usó '" + o.finalStrategyId() + "' tras el fallo");
        if (o.result() instanceof Result.Success<TextAnalysis> s) {
            out.println("  Resultado : " + s.value().summary());
            s.value().notes().forEach(n -> out.println("              · " + n));
        } else if (o.result() instanceof Result.Failure<TextAnalysis> f) {
            out.println("  Resultado : ERROR " + f.error());
        }
    }

    void plugins(List<LoadedPlugin> plugins, List<String> errors) {
        out.printf("  %-8s %-9s %-7s %-40s %s%n", "ID", "LENGUAJE", "VERSIÓN", "CLASE", "DESCRIPCIÓN");
        for (LoadedPlugin p : plugins) {
            out.printf("  %-8s %-9s %-7s %-40s %s%n", p.id(), p.language(), p.version(), p.className(), p.description());
        }
        errors.forEach(e -> out.println("  ✗ " + e));
    }

    void history(List<ExecutionRecord> rows) {
        if (rows.isEmpty()) {
            out.println("  (sin registros)");
            return;
        }
        out.printf("  %-4s %-19s %-8s %-12s %9s %10s  %-5s %s%n", "ID", "FECHA", "COMPONENTE", "MODO", "CARACT.", "MS", "OK", "MOTIVO");
        for (ExecutionRecord r : rows) {
            out.printf(Locale.ROOT, "  %-4d %-19s %-8s %-12s %9d %10.3f  %-5s %s%n", r.id(),
                    r.createdAt().toString().replace('T', ' ').substring(0, 19), r.strategyId(), r.mode(),
                    r.textLength(), r.elapsedMs(), r.ok() ? "sí" : "NO", r.reason());
        }
    }

    void counts(Map<String, Long> counts) {
        counts.forEach((id, n) -> out.printf("  %-10s %d ejecuciones%n", id, n));
    }

    void line(String text) {
        out.println(text);
    }
}
