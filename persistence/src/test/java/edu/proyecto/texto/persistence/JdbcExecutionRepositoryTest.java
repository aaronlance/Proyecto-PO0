package edu.proyecto.texto.persistence;

import static org.junit.jupiter.api.Assertions.*;

import edu.proyecto.texto.api.ProcessingMode;
import edu.proyecto.texto.domain.ExecutionRecord;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** CRUD completo contra H2 en memoria (una base aislada por prueba). */
class JdbcExecutionRepositoryTest {

    private JdbcExecutionRepository repo;

    @BeforeEach
    void abrir() {
        repo = new JdbcExecutionRepository(DbConfig.inMemory("t" + UUID.randomUUID().toString().replace("-", "")));
    }

    private static ExecutionRecord rec(String id, boolean ok) {
        return ExecutionRecord.now(id, ProcessingMode.NORMAL, 100, 1.25, ok, "motivo", ok ? null : "error");
    }

    @Test
    void createAsignaId() {
        ExecutionRecord saved = repo.save(rec("fast", true));
        assertNotNull(saved.id());
        assertEquals("fast", saved.strategyId());
    }

    @Test
    void readPorIdRecuperaTodosLosCampos() {
        ExecutionRecord saved = repo.save(rec("safe", false));
        ExecutionRecord found = repo.findById(saved.id()).orElseThrow();
        assertEquals("safe", found.strategyId());
        assertEquals(ProcessingMode.NORMAL, found.mode());
        assertEquals(100, found.textLength());
        assertEquals(1.25, found.elapsedMs(), 1e-9);
        assertFalse(found.ok());
        assertEquals("error", found.error());
        assertEquals("motivo", found.reason());
    }

    @Test
    void readDeUnIdInexistenteEsVacio() {
        assertTrue(repo.findById(99999).isEmpty());
    }

    @Test
    void findAllYFindRecentRespetanElOrdenCronologico() {
        for (int i = 0; i < 5; i++) repo.save(rec("s" + i, true));
        assertEquals(List.of("s0", "s1", "s2", "s3", "s4"), repo.findAll().stream().map(ExecutionRecord::strategyId).toList());
        assertEquals(List.of("s3", "s4"), repo.findRecent(2).stream().map(ExecutionRecord::strategyId).toList());
        assertTrue(repo.findRecent(0).isEmpty());
    }

    @Test
    void findByStrategyYConteos() {
        repo.save(rec("fast", true));
        repo.save(rec("fast", true));
        repo.save(rec("safe", true));
        assertEquals(2, repo.findByStrategy("fast").size());
        assertEquals(Map.of("fast", 2L, "safe", 1L), repo.countByStrategy());
    }

    @Test
    void updateModificaElRegistro() {
        ExecutionRecord saved = repo.save(rec("fast", true));
        ExecutionRecord changed = new ExecutionRecord(saved.id(), "fast", ProcessingMode.PRECISION, 5, 9.5, false,
                "nuevo", "falló", saved.createdAt());
        assertTrue(repo.update(changed));
        ExecutionRecord found = repo.findById(saved.id()).orElseThrow();
        assertEquals(ProcessingMode.PRECISION, found.mode());
        assertFalse(found.ok());
        assertEquals("nuevo", found.reason());
    }

    @Test
    void updateDeUnoInexistenteDevuelveFalse() {
        assertFalse(repo.update(rec("fast", true).withId(12345)));
    }

    @Test
    void updateSinIdEsUnError() {
        assertThrows(IllegalArgumentException.class, () -> repo.update(rec("fast", true)));
    }

    @Test
    void deleteBorraUnoYDeleteAllBorraTodo() {
        ExecutionRecord a = repo.save(rec("a", true));
        repo.save(rec("b", true));
        repo.save(rec("c", true));
        assertTrue(repo.delete(a.id()));
        assertFalse(repo.delete(a.id()));
        assertEquals(2, repo.deleteAll());
        assertTrue(repo.findAll().isEmpty());
    }

    @Test
    void textosLargosSeRecortanEnLugarDeFallar() {
        ExecutionRecord saved = repo.save(ExecutionRecord.now("fast", ProcessingMode.NORMAL, 1, 1, true, "x".repeat(2000), null));
        assertEquals(500, repo.findById(saved.id()).orElseThrow().reason().length());
    }

    @Test
    void lasRestriccionesDelEsquemaSeRespetan() {
        ExecutionRecord negative = ExecutionRecord.now("fast", ProcessingMode.NORMAL, -1, 1, true, null, null);
        assertThrows(PersistenceException.class, () -> repo.save(negative));
    }

    @Test
    void reabrirElRepositorioNoDuplicaNiPierdeElEsquema() {
        DbConfig cfg = DbConfig.inMemory("reopen" + UUID.randomUUID().toString().replace("-", ""));
        new JdbcExecutionRepository(cfg).save(rec("fast", true));
        assertEquals(1, new JdbcExecutionRepository(cfg).findAll().size());
    }
}
