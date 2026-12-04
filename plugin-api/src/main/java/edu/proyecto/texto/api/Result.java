package edu.proyecto.texto.api;

import java.util.Optional;
import java.util.function.Function;

/**
 * Resultado de ejecutar un componente: éxito o fallo (tipo suma sellado).
 *
 * @param <O> tipo del valor producido
 */
public sealed interface Result<O> permits Result.Success, Result.Failure {

    /** Componente que produjo el resultado. */
    String strategyId();

    /** Tiempo de ejecución en nanosegundos. */
    long elapsedNanos();

    /** Tiempo de ejecución en milisegundos (con decimales). */
    default double elapsedMs() {
        return elapsedNanos() / 1_000_000.0;
    }

    default boolean isSuccess() {
        return this instanceof Success<O>;
    }

    /** Valor producido, si hubo éxito. */
    default Optional<O> toOptional() {
        return this instanceof Success<O> s ? Optional.of(s.value()) : Optional.empty();
    }

    /** Transforma el valor sin tocar el fallo (functor). */
    default <R> Result<R> map(Function<? super O, ? extends R> f) {
        return switch (this) {
            case Success<O> s -> new Success<>(s.strategyId(), f.apply(s.value()), s.elapsedNanos());
            case Failure<O> x -> new Failure<>(x.strategyId(), x.error(), x.elapsedNanos());
        };
    }

    static <O> Result<O> success(String strategyId, O value, long elapsedNanos) {
        return new Success<>(strategyId, value, elapsedNanos);
    }

    static <O> Result<O> failure(String strategyId, String error, long elapsedNanos) {
        return new Failure<>(strategyId, error, elapsedNanos);
    }

    /** Ejecución correcta. */
    record Success<O>(String strategyId, O value, long elapsedNanos) implements Result<O> {}

    /** Ejecución fallida (el error viaja como dato, no como excepción). */
    record Failure<O>(String strategyId, String error, long elapsedNanos) implements Result<O> {}
}
