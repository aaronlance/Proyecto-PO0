package edu.proyecto.texto.core;

/** Un plugin no pudo descubrirse, validarse o construirse. */
public class PluginLoadException extends Exception {
    public PluginLoadException(String message) { super(message); }
    public PluginLoadException(String message, Throwable cause) { super(message, cause); }
}
