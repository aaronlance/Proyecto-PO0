package edu.proyecto.texto.core;

/** La configuración JSON es inválida o no se pudo leer. */
public class ConfigException extends Exception {
    public ConfigException(String message) { super(message); }
    public ConfigException(String message, Throwable cause) { super(message, cause); }
}
