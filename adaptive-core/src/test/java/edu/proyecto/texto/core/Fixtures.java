package edu.proyecto.texto.core;

import edu.proyecto.texto.api.*;
import java.util.List;
import java.util.OptionalDouble;

/** Clases de apoyo para probar la validación por Reflection y el selector. */
public final class Fixtures {
    private Fixtures() {}

    static TextAnalysis empty() {
        return new TextAnalysis(0, 0, 0, 0, List.of(), OptionalDouble.empty(), List.of());
    }

    /** Plugin válido que declara el contrato con genéricos directamente (sin la clase abstracta). */
    @PluginInfo(id = "direct")
    public static class DirectStrategy implements Strategy<String, TextAnalysis> {
        @Override public String id() { return "direct"; }
        @Override public boolean supports(Context c) { return true; }
        @Override public Result<TextAnalysis> execute(String in) { return Result.success("direct", empty(), 0); }
    }

    /** Sin @PluginInfo. */
    public static class NoInfo extends AbstractTextStrategy {
        public NoInfo() { super("noinfo"); }
        @Override protected TextAnalysis analyze(String i) { return empty(); }
    }

    /** La anotación dice otro id. */
    @PluginInfo(id = "otro")
    public static class WrongAnnotationId extends AbstractTextStrategy {
        public WrongAnnotationId() { super("wrong"); }
        @Override protected TextAnalysis analyze(String i) { return empty(); }
    }

    @PluginInfo(id = "abs")
    public abstract static class Abstract extends AbstractTextStrategy {
        protected Abstract() { super("abs"); }
    }

    @PluginInfo(id = "nopub")
    public static class NoPublicConstructor extends AbstractTextStrategy {
        NoPublicConstructor() { super("nopub"); }
        @Override protected TextAnalysis analyze(String i) { return empty(); }
    }

    @PluginInfo(id = "boom")
    public static class ThrowingConstructor extends AbstractTextStrategy {
        public ThrowingConstructor() { super("boom"); throw new IllegalStateException("no arranca"); }
        @Override protected TextAnalysis analyze(String i) { return empty(); }
    }

    /** Strategy con tipos genéricos equivocados. */
    @PluginInfo(id = "ints")
    public static class IntStrategy implements Strategy<Integer, TextAnalysis> {
        @Override public String id() { return "ints"; }
        @Override public boolean supports(Context c) { return true; }
        @Override public Result<TextAnalysis> execute(Integer in) { return Result.success("ints", empty(), 0); }
    }

    /** Estrategia falsa configurable para pruebas de selector y motor. */
    public static class Fake extends AbstractTextStrategy {
        private final boolean supported;
        private final boolean fails;
        public Fake(String id, boolean supported, boolean fails) { super(id); this.supported = supported; this.fails = fails; }
        @Override public boolean supports(Context c) { return supported; }
        @Override protected TextAnalysis analyze(String i) {
            if (fails) throw new IllegalStateException("falla " + id());
            return new TextAnalysis(i.length(), 0, 0, 0, List.of(), OptionalDouble.empty(), List.of(id()));
        }
    }

    static LoadedPlugin loaded(Strategy<String, TextAnalysis> s) {
        return new LoadedPlugin(s.id(), s.getClass().getName(), "test", "Java", "fake", s);
    }
}
