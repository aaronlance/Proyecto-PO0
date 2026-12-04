package edu.proyecto.texto.api;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ResultTest {

    @Test
    void successExponeElValor() {
        Result<Integer> r = Result.success("x", 42, 2_000_000);
        assertTrue(r.isSuccess());
        assertEquals(42, r.toOptional().orElseThrow());
        assertEquals(2.0, r.elapsedMs(), 1e-9);
        assertEquals("x", r.strategyId());
    }

    @Test
    void failureNoTieneValor() {
        Result<Integer> r = Result.failure("x", "boom", 5);
        assertFalse(r.isSuccess());
        assertTrue(r.toOptional().isEmpty());
    }

    @Test
    void mapTransformaElExitoYConservaElFallo() {
        assertEquals("42", Result.success("x", 42, 1).map(String::valueOf).toOptional().orElseThrow());
        Result<String> failed = Result.<Integer>failure("x", "boom", 1).map(String::valueOf);
        assertInstanceOf(Result.Failure.class, failed);
    }

    @Test
    void patternMatchingSobreElTipoSellado() {
        Result<String> r = Result.success("x", "ok", 1);
        String text = switch (r) {
            case Result.Success<String> s -> "S:" + s.value();
            case Result.Failure<String> f -> "F:" + f.error();
        };
        assertEquals("S:ok", text);
    }
}
