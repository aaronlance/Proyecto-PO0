package edu.proyecto.texto.launcher;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CliTest {

    private ByteArrayOutputStream buffer;
    private Main.Cli cli;
    private Path env;

    @BeforeEach
    void preparar(@TempDir Path dir) throws Exception {
        buffer = new ByteArrayOutputStream();
        cli = new Main.Cli(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        env = dir.resolve(".env");
        Files.writeString(env, "DB_URL=jdbc:h2:mem:cli" + UUID.randomUUID().toString().replace("-", "") + ";DB_CLOSE_DELAY=-1\n");
    }

    private String out() { return buffer.toString(StandardCharsets.UTF_8); }

    private int run(String... args) { return cli.run(args); }

    @Test
    void ayudaYComandoDesconocido() {
        assertEquals(0, run("help"));
        assertTrue(out().contains("Uso: launcher"));
        assertEquals(2, run("volar"));
    }

    @Test
    void listaLosPluginsDescubiertosPorReflection() {
        assertEquals(0, run("plugins"));
        assertTrue(out().contains("FastStrategy"));
        assertTrue(out().contains("PreciseStrategy"));
        assertTrue(out().contains("Scala"));
    }

    @Test
    void analizaUnTextoYLoGuardaEnElHistorial() {
        assertEquals(0, run("analyze", "--text", "Hola mundo. Esto es una prueba.", "--mode", "precision", "--env", env.toString()));
        assertTrue(out().contains("precise"));
        assertEquals(0, run("history", "--env", env.toString()));
        assertTrue(out().contains("PRECISION"));
        assertEquals(0, run("stats", "--env", env.toString()));
        assertTrue(out().contains("1 ejecuciones"));
        assertEquals(0, run("clear", "--env", env.toString()));
        assertTrue(out().contains("Se borraron 1"));
    }

    @Test
    void analizaUnArchivo(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("t.txt");
        Files.writeString(f, "Primera línea.\nSegunda línea.");
        assertEquals(0, run("analyze", "--file", f.toString(), "--env", env.toString()));
        assertTrue(out().contains("lineas=2"));
    }

    @Test
    void erroresDeUsoDevuelvenCodigoDistintoDeCero() {
        assertEquals(1, run("analyze", "--env", env.toString()));                      // falta texto
        assertEquals(1, run("analyze", "--text", "a", "--file", "b"));                 // ambos
        assertEquals(1, run("analyze", "--text", "a", "--mode", "turbo", "--env", env.toString()));
        assertEquals(1, run("analyze", "--file", "/no/existe.txt", "--env", env.toString()));
        assertEquals(1, run("plugins", "--config", "/no/existe.json"));
        assertEquals(1, run("history", "--limit"));
        assertTrue(out().contains("ERROR"));
    }

    @Test
    void laDemoCompletaTerminaBien() {
        assertEquals(0, run("demo"));
        assertTrue(out().contains("PERSISTENCIA"));
    }
}
