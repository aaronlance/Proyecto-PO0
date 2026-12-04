package edu.proyecto.texto.domain;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Puerto de persistencia (inversión de dependencias): el núcleo depende de esta interfaz
 * y el módulo {@code persistence} aporta la implementación JDBC.
 */
public interface ExecutionRepository {

    /** CREATE: guarda y devuelve el registro con su id asignado. */
    ExecutionRecord save(ExecutionRecord record);

    /** READ: busca por id. */
    Optional<ExecutionRecord> findById(long id);

    /** READ: todos, del más antiguo al más reciente. */
    List<ExecutionRecord> findAll();

    /** READ: las últimas {@code limit} ejecuciones, del más antiguo al más reciente. */
    List<ExecutionRecord> findRecent(int limit);

    /** READ: ejecuciones de un componente. */
    List<ExecutionRecord> findByStrategy(String strategyId);

    /** READ: cantidad de ejecuciones por componente. */
    Map<String, Long> countByStrategy();

    /** UPDATE: actualiza un registro existente; false si no existe. */
    boolean update(ExecutionRecord record);

    /** DELETE: borra por id; false si no existía. */
    boolean delete(long id);

    /** DELETE: borra todo y devuelve cuántos registros eliminó. */
    int deleteAll();
}
