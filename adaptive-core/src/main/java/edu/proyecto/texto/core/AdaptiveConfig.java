package edu.proyecto.texto.core;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.proyecto.texto.domain.Thresholds;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Configuración del sistema leída de un JSON: qué plugins existen, a quién apunta cada regla
 * y qué umbrales se usan. Cambiar el comportamiento no requiere recompilar.
 *
 * @param plugins          plugins declarados (id + clase completa)
 * @param fallbackStrategy componente de respaldo cuando otro falla
 * @param routing          componente al que apunta cada regla
 * @param thresholds       umbrales numéricos (si falta, se usan los valores por defecto)
 */
public record AdaptiveConfig(List<PluginEntry> plugins, String fallbackStrategy, Routing routing, Thresholds thresholds) {

    /** Plugin declarado en la configuración. */
    public record PluginEntry(String id, String className) {}

    /** Qué componente usa cada regla. */
    public record Routing(String precision, String large, String experimental, String defaultStrategy) {}

    public AdaptiveConfig {
        if (plugins == null || plugins.isEmpty()) throw new IllegalArgumentException("Debe declarar al menos un plugin");
        if (fallbackStrategy == null || fallbackStrategy.isBlank()) throw new IllegalArgumentException("Falta fallbackStrategy");
        if (routing == null) throw new IllegalArgumentException("Falta routing");
        plugins = List.copyOf(plugins);
        thresholds = thresholds == null ? Thresholds.defaults() : thresholds;
    }

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** Lee la configuración desde un flujo JSON. */
    public static AdaptiveConfig read(InputStream in) throws ConfigException {
        try {
            return MAPPER.readValue(in, AdaptiveConfig.class);
        } catch (JsonProcessingException e) {
            throw new ConfigException("Configuración inválida: " + e.getOriginalMessage(), e);
        } catch (IOException e) {
            throw new ConfigException("No se pudo leer la configuración", e);
        }
    }

    /** Lee la configuración desde un archivo del disco. */
    public static AdaptiveConfig fromFile(Path path) throws ConfigException {
        try (InputStream in = Files.newInputStream(path)) {
            return read(in);
        } catch (IOException e) {
            throw new ConfigException("No se pudo abrir " + path, e);
        }
    }

    /** Lee la configuración desde un recurso del classpath. */
    public static AdaptiveConfig fromResource(String resource) throws ConfigException {
        try (InputStream in = AdaptiveConfig.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) throw new ConfigException("No existe el recurso " + resource);
            return read(in);
        } catch (IOException e) {
            throw new ConfigException("No se pudo leer " + resource, e);
        }
    }

    /** Ids a los que apunta el enrutamiento (sin repetir). */
    public List<String> routedIds() {
        return Stream.of(routing.precision(), routing.large(), routing.experimental(), routing.defaultStrategy())
                .distinct().toList();
    }
}
