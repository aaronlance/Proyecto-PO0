package edu.proyecto.texto.launcher;

import edu.proyecto.texto.api.ProcessingMode;
import edu.proyecto.texto.core.AdaptiveConfig;
import edu.proyecto.texto.core.AdaptiveEngine;
import edu.proyecto.texto.core.ConfigException;
import edu.proyecto.texto.core.Outcome;
import edu.proyecto.texto.core.PluginLoadException;
import edu.proyecto.texto.core.PluginLoader;
import edu.proyecto.texto.domain.ExecutionRepository;
import edu.proyecto.texto.persistence.DbConfig;
import edu.proyecto.texto.persistence.JdbcExecutionRepository;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/**
 * Punto de entrada. Comandos: {@code demo}, {@code analyze}, {@code plugins}, {@code history}, {@code stats},
 * {@code clear}, {@code help}. Ejemplo: {@code ./mvnw -pl launcher exec:java -Dexec.args="demo"}.
 */
public final class Main {

    private static final int DEFAULT_HISTORY = 15;

    private Main() {}

    public static void main(String[] args) {
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        int code = new Cli(out).run(args);
        if (code != 0) System.exit(code);
    }

    /** Lógica de línea de comandos, separada de {@code main} para poder probarla. */
    static final class Cli {
        private final ConsoleReporter reporter;

        Cli(PrintStream out) {
            this.reporter = new ConsoleReporter(out);
        }

        int run(String[] args) {
            String command = args.length == 0 ? "demo" : args[0];
            List<String> rest = Arrays.asList(args).subList(Math.min(1, args.length), args.length);
            try {
                return switch (command) {
                    case "demo" -> demo(rest);
                    case "analyze" -> analyze(rest);
                    case "plugins" -> plugins(rest);
                    case "history" -> history(rest);
                    case "stats" -> stats(rest);
                    case "clear" -> clear(rest);
                    case "help", "--help", "-h" -> { help(); yield 0; }
                    default -> { reporter.line("Comando desconocido: " + command); help(); yield 2; }
                };
            } catch (ConfigException | PluginLoadException | IllegalArgumentException e) {
                reporter.line("ERROR: " + e.getMessage());
                return 1;
            } catch (RuntimeException e) {
                reporter.line("ERROR inesperado: " + e);
                return 1;
            }
        }

        // ------------------------------------------------------------ comandos
        private int demo(List<String> opts) throws ConfigException, PluginLoadException {
            // La demo usa una base en memoria para no tocar el historial real del usuario.
            ExecutionRepository repo = new JdbcExecutionRepository(DbConfig.inMemory("demo"));
            AdaptiveEngine engine = buildEngine(opts, repo, false);
            new ScenarioRunner(engine, reporter).runAll();

            reporter.title("PERSISTENCIA · lo que quedó guardado por JDBC");
            reporter.history(repo.findAll());
            reporter.counts(repo.countByStrategy());
            return 0;
        }

        private int analyze(List<String> opts) throws ConfigException, PluginLoadException {
            String file = option(opts, "--file");
            String text = option(opts, "--text");
            if ((file == null) == (text == null)) {
                throw new IllegalArgumentException("Indique exactamente una de estas opciones: --file <ruta> o --text \"...\"");
            }
            ProcessingMode mode = ProcessingMode.parse(optionOr(opts, "--mode", "normal"));
            if (file != null) {
                try {
                    text = Files.readString(Path.of(file), StandardCharsets.UTF_8);
                } catch (IOException e) {
                    throw new IllegalArgumentException("No se pudo leer el archivo: " + file);
                }
            }
            ExecutionRepository repo = openRepository(opts);
            AdaptiveEngine engine = buildEngine(opts, repo, true);
            reporter.title("ANÁLISIS · modo " + mode);
            reporter.metrics(engine.monitor().snapshot());
            Outcome outcome = engine.process(text, mode);
            reporter.outcome(text.length(), outcome);
            return outcome.result().isSuccess() ? 0 : 1;
        }

        private int plugins(List<String> opts) throws ConfigException, PluginLoadException {
            AdaptiveEngine engine = buildEngine(opts, null, false);
            reporter.title("PLUGINS cargados por Reflection");
            reporter.plugins(engine.registry().all(), engine.registry().loadErrors());
            return 0;
        }

        private int history(List<String> opts) {
            int limit = Integer.parseInt(optionOr(opts, "--limit", String.valueOf(DEFAULT_HISTORY)));
            reporter.title("HISTORIAL · últimas " + limit + " ejecuciones");
            reporter.history(openRepository(opts).findRecent(limit));
            return 0;
        }

        private int stats(List<String> opts) {
            reporter.title("ESTADÍSTICAS por componente");
            reporter.counts(openRepository(opts).countByStrategy());
            return 0;
        }

        private int clear(List<String> opts) {
            int n = openRepository(opts).deleteAll();
            reporter.line("Se borraron " + n + " registros.");
            return 0;
        }

        private void help() {
            reporter.line("""
                    Procesador de texto adaptable

                    Uso: launcher <comando> [opciones]

                      demo                           Ejecuta los 4 escenarios (usa una base en memoria)
                      analyze --file F | --text T    Analiza un texto con el componente que el sistema elija
                              [--mode normal|precision|experimental]
                      plugins                        Lista los plugins descubiertos por Reflection
                      history [--limit N]            Últimas ejecuciones guardadas
                      stats                          Ejecuciones por componente
                      clear                          Borra el historial

                    Opciones comunes: --config <archivo.json>   --env <archivo .env>""");
        }

        // ---------------------------------------------------------- utilidades
        private ExecutionRepository openRepository(List<String> opts) {
            DbConfig cfg = DbConfig.load(Path.of(optionOr(opts, "--env", ".env")));
            return new JdbcExecutionRepository(cfg);
        }

        private AdaptiveEngine buildEngine(List<String> opts, ExecutionRepository repo, boolean preload)
                throws ConfigException, PluginLoadException {
            String configPath = option(opts, "--config");
            AdaptiveConfig config = configPath == null
                    ? AdaptiveConfig.fromResource("adaptive.json")
                    : AdaptiveConfig.fromFile(Path.of(configPath));
            AdaptiveEngine engine = AdaptiveEngine.create(config, new PluginLoader());
            if (repo != null) {
                if (preload) engine.monitor().preload(repo.findRecent(config.thresholds().windowSize()));
                engine.addListener(repo::save);
            }
            return engine;
        }

        private static String option(List<String> opts, String name) {
            int i = opts.indexOf(name);
            if (i < 0) return null;
            if (i + 1 >= opts.size()) throw new IllegalArgumentException("Falta el valor de " + name);
            return opts.get(i + 1);
        }

        private static String optionOr(List<String> opts, String name, String fallback) {
            String v = option(opts, name);
            return v == null ? fallback : v;
        }
    }
}
