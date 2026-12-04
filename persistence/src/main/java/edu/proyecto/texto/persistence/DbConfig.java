package edu.proyecto.texto.persistence;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Parámetros de conexión. Las credenciales NUNCA viven en el código ni en GitHub:
 * se leen de variables de entorno o de un archivo {@code .env} local (ignorado por git).
 *
 * @param url      URL JDBC
 * @param user     usuario
 * @param password contraseña
 */
public record DbConfig(String url, String user, String password) {

    public static final String DEFAULT_URL = "jdbc:h2:file:./data/metrics";

    public DbConfig {
        if (url == null || url.isBlank()) throw new IllegalArgumentException("DB_URL vacío");
        user = user == null ? "sa" : user;
        password = password == null ? "" : password;
    }

    /** Base H2 en memoria, aislada por nombre (pruebas y demostraciones). */
    public static DbConfig inMemory(String name) {
        return new DbConfig("jdbc:h2:mem:" + name + ";DB_CLOSE_DELAY=-1", "sa", "");
    }

    /** Carga la configuración: variables de entorno > archivo .env > valores por defecto. */
    public static DbConfig load(Path envFile) {
        Map<String, String> values = new HashMap<>(readEnvFile(envFile));
        for (String key : new String[]{"DB_URL", "DB_USER", "DB_PASSWORD"}) {
            String fromEnv = System.getenv(key);
            if (fromEnv != null) values.put(key, fromEnv);
        }
        return new DbConfig(values.getOrDefault("DB_URL", DEFAULT_URL),
                values.getOrDefault("DB_USER", "sa"),
                values.getOrDefault("DB_PASSWORD", ""));
    }

    static Map<String, String> readEnvFile(Path file) {
        Map<String, String> map = new HashMap<>();
        if (file == null || !Files.isRegularFile(file)) return map;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String l = line.strip();
                int eq = l.indexOf('=');
                if (l.isEmpty() || l.startsWith("#") || eq <= 0) continue;
                map.put(l.substring(0, eq).strip(), l.substring(eq + 1).strip());
            }
        } catch (IOException e) {
            throw new PersistenceException("No se pudo leer " + file, e);
        }
        return map;
    }

    /** Evita imprimir la contraseña en logs. */
    @Override
    public String toString() {
        return "DbConfig[url=" + url + ", user=" + user + ", password=****]";
    }
}
