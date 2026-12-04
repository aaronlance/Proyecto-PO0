package edu.proyecto.texto.api;

/**
 * Contrato único de todo componente intercambiable del sistema.
 *
 * <p>El núcleo adaptativo solo conoce esta interfaz: nunca una clase concreta.
 * Cualquier implementación (Java o Scala) que la cumpla puede ser descubierta con Reflection
 * y ejecutada sin cambiar el resto de la aplicación.</p>
 *
 * @param <I> tipo de entrada
 * @param <O> tipo de salida
 */
public interface Strategy<I, O> {

    /** Identificador único y estable del componente (se usa en métricas, reglas y configuración). */
    String id();

    /**
     * Indica si el componente puede atender el contexto actual.
     * El selector descarta los componentes que respondan {@code false}.
     */
    boolean supports(Context context);

    /** Ejecuta el componente. Nunca debe lanzar excepciones: los errores viajan en {@link Result.Failure}. */
    Result<O> execute(I input);
}
