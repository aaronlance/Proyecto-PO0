package edu.proyecto.texto.api;

/**
 * Clase abstracta base de los componentes de análisis de texto (patrón Template Method).
 *
 * <p>Centraliza lo común: medir el tiempo, validar y convertir cualquier excepción en un
 * {@link Result.Failure}. Las subclases solo implementan {@link #analyze(String)}.
 * Sirve igual para clases Java y Scala.</p>
 */
public abstract class AbstractTextStrategy implements Strategy<String, TextAnalysis> {

    private final String id;

    protected AbstractTextStrategy(String id) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("id vacío");
        this.id = id;
    }

    @Override
    public final String id() {
        return id;
    }

    /** Por defecto acepta cualquier contexto; las subclases pueden restringirlo. */
    @Override
    public boolean supports(Context context) {
        return true;
    }

    @Override
    public final Result<TextAnalysis> execute(String input) {
        long t0 = System.nanoTime();
        try {
            TextAnalysis analysis = analyze(input);
            return Result.success(id, analysis, System.nanoTime() - t0);
        } catch (RuntimeException e) {
            String msg = e.getClass().getSimpleName() + ": " + e.getMessage();
            return Result.failure(id, msg, System.nanoTime() - t0);
        }
    }

    /** Algoritmo propio de cada componente. Puede lanzar excepciones de runtime. */
    protected abstract TextAnalysis analyze(String input);

    /** Validación común: el texto no puede ser nulo. */
    protected static String requireText(String input) {
        if (input == null) throw new IllegalArgumentException("Texto nulo");
        return input;
    }
}
