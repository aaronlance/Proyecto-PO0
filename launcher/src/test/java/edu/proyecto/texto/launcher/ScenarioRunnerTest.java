package edu.proyecto.texto.launcher;

import static org.junit.jupiter.api.Assertions.*;

import edu.proyecto.texto.core.AdaptiveConfig;
import edu.proyecto.texto.core.AdaptiveEngine;
import edu.proyecto.texto.core.Outcome;
import edu.proyecto.texto.core.PluginLoader;
import edu.proyecto.texto.domain.ExecutionRepository;
import edu.proyecto.texto.persistence.DbConfig;
import edu.proyecto.texto.persistence.JdbcExecutionRepository;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Prueba de aceptación: los escenarios de la consigna, con la configuración real, plugins reales y JDBC. */
class ScenarioRunnerTest {

    @Test
    void losEscenariosCambianDeComponenteAutomaticamenteYSePersisten() throws Exception {
        ExecutionRepository repo = new JdbcExecutionRepository(DbConfig.inMemory("s" + UUID.randomUUID().toString().replace("-", "")));
        AdaptiveEngine engine = AdaptiveEngine.create(AdaptiveConfig.fromResource("adaptive.json"), new PluginLoader());
        engine.addListener(repo::save);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        List<Outcome> o = new ScenarioRunner(engine, new ConsoleReporter(new PrintStream(buffer, true, StandardCharsets.UTF_8))).runAll();

        assertEquals(6, o.size());
        assertEquals("safe", o.get(0).finalStrategyId());      // 1: texto corto
        assertEquals("fast", o.get(1).finalStrategyId());      // 2: texto grande
        assertEquals("precise", o.get(2).finalStrategyId());   // 3: precisión (Scala)
        assertTrue(o.get(3).fallbackUsed());                   // 4a: flaky falla → respaldo
        assertTrue(o.get(4).fallbackUsed());                   // 4b: vuelve a fallar
        assertFalse(o.get(5).fallbackUsed());                  // 4c: cuarentena, ya no se intenta
        assertEquals("safe", o.get(5).decision().strategyId());
        o.forEach(x -> assertTrue(x.result().isSuccess()));

        assertEquals(8, repo.findAll().size());                // 6 peticiones, 2 con intento extra
        assertEquals(2L, repo.countByStrategy().get("flaky"));

        String log = buffer.toString(StandardCharsets.UTF_8);
        assertTrue(log.contains("cuarentena"));
        assertTrue(log.contains("ESCENARIO 3"));
    }

    @Test
    void elTextoGrandeSuperaElUmbralConfigurado() throws Exception {
        AdaptiveConfig cfg = AdaptiveConfig.fromResource("adaptive.json");
        assertTrue(ScenarioRunner.largeText(250_000).length() >= 250_000);
        assertTrue(ScenarioRunner.largeText(250_000).length() > cfg.thresholds().largeTextChars());
    }
}
