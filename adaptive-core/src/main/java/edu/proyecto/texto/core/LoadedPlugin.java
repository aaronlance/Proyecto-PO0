package edu.proyecto.texto.core;

import edu.proyecto.texto.api.Strategy;
import edu.proyecto.texto.api.TextAnalysis;

/** Plugin ya validado y construido, junto con los metadatos leídos por Reflection. */
public record LoadedPlugin(String id, String className, String version, String language, String description,
                           Strategy<String, TextAnalysis> strategy) {}
