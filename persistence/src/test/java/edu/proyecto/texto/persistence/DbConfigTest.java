package edu.proyecto.texto.persistence;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DbConfigTest {

    @Test
    void leeUnArchivoEnvIgnorandoComentarios(@TempDir Path dir) throws Exception {
        Path env = dir.resolve(".env");
        Files.writeString(env, "# comentario\nDB_URL=jdbc:h2:mem:x\nDB_USER = admin\n\nDB_PASSWORD=secreto\nruido\n");
        Map<String, String> values = DbConfig.readEnvFile(env);
        assertEquals("jdbc:h2:mem:x", values.get("DB_URL"));
        assertEquals("admin", values.get("DB_USER"));
        assertEquals("secreto", values.get("DB_PASSWORD"));
        assertEquals(3, values.size());
    }

    @Test
    void sinArchivoUsaValoresPorDefecto(@TempDir Path dir) {
        assertTrue(DbConfig.readEnvFile(dir.resolve("no-existe")).isEmpty());
        DbConfig cfg = DbConfig.load(dir.resolve("no-existe"));
        assertNotNull(cfg.url());
    }

    @Test
    void laContrasenaNuncaApareceEnToString() {
        assertFalse(new DbConfig("jdbc:h2:mem:x", "sa", "supersecreta").toString().contains("supersecreta"));
    }

    @Test
    void urlVaciaSeRechaza() {
        assertThrows(IllegalArgumentException.class, () -> new DbConfig(" ", "sa", ""));
    }

    @Test
    void usuarioYClaveNulosTienenValorPorDefecto() {
        DbConfig cfg = new DbConfig("jdbc:h2:mem:x", null, null);
        assertEquals("sa", cfg.user());
        assertEquals("", cfg.password());
    }
}
