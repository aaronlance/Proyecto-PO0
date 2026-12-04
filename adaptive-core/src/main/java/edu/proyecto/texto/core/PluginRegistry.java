package edu.proyecto.texto.core;

import edu.proyecto.texto.api.Strategy;
import edu.proyecto.texto.api.TextAnalysis;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Catálogo de plugins disponibles. Es tolerante: un plugin roto no tumba el sistema, queda
 * registrado en {@link #loadErrors()} y los demás siguen funcionando.
 */
public final class PluginRegistry {

    private final Map<String, LoadedPlugin> plugins = new LinkedHashMap<>();
    private final List<String> loadErrors = new ArrayList<>();

    private PluginRegistry() {}

    /** Carga todas las entradas de la configuración usando Reflection. */
    public static PluginRegistry load(List<AdaptiveConfig.PluginEntry> entries, PluginLoader loader) {
        PluginRegistry registry = new PluginRegistry();
        for (AdaptiveConfig.PluginEntry e : entries) {
            try {
                registry.plugins.put(e.id(), loader.load(e.id(), e.className()));
            } catch (PluginLoadException ex) {
                registry.loadErrors.add(e.id() + ": " + ex.getMessage());
            }
        }
        return registry;
    }

    /** Construye un catálogo con plugins ya instanciados (útil en pruebas). */
    public static PluginRegistry of(Collection<LoadedPlugin> loaded) {
        PluginRegistry registry = new PluginRegistry();
        loaded.forEach(p -> registry.plugins.put(p.id(), p));
        return registry;
    }

    public boolean contains(String id) { return plugins.containsKey(id); }

    public Optional<LoadedPlugin> plugin(String id) { return Optional.ofNullable(plugins.get(id)); }

    public Optional<Strategy<String, TextAnalysis>> strategy(String id) {
        return plugin(id).map(LoadedPlugin::strategy);
    }

    /** Plugins cargados, en el orden de la configuración. */
    public List<LoadedPlugin> all() { return List.copyOf(plugins.values()); }

    /** Errores de los plugins que no pudieron cargarse. */
    public List<String> loadErrors() { return List.copyOf(loadErrors); }
}
