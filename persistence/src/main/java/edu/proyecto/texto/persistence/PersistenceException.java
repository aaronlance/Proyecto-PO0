package edu.proyecto.texto.persistence;

/** Error de acceso a la base de datos (envuelve SQLException para no filtrar JDBC al resto del sistema). */
public class PersistenceException extends RuntimeException {
    public PersistenceException(String message, Throwable cause) { super(message, cause); }
    public PersistenceException(String message) { super(message); }
}
