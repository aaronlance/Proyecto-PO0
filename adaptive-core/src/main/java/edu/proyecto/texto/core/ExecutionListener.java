package edu.proyecto.texto.core;

import edu.proyecto.texto.domain.ExecutionRecord;

/** Observador de ejecuciones (patrón Observer). Se puede implementar con una lambda. */
@FunctionalInterface
public interface ExecutionListener {
    void onExecution(ExecutionRecord record);
}
