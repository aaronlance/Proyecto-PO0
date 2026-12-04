package edu.proyecto.texto.core;

import static org.junit.jupiter.api.Assertions.*;

import edu.proyecto.texto.api.PluginInfo;
import java.util.List;
import org.junit.jupiter.api.Test;

class PluginLoaderTest {

    private final PluginLoader loader = new PluginLoader();
    private static final String FIX = Fixtures.class.getName() + "$";

    private String failure(String id, String className) {
        return assertThrows(PluginLoadException.class, () -> loader.load(id, className)).getMessage();
    }

    @Test
    void cargaPluginJavaConSusMetadatos() throws Exception {
        LoadedPlugin p = loader.load("fast", "edu.proyecto.texto.plugins.FastStrategy");
        assertEquals("fast", p.strategy().id());
        assertEquals("Java", p.language());
        assertEquals("1.1.0", p.version());
    }

    @Test
    void cargaPluginScalaPorElMismoContrato() throws Exception {
        LoadedPlugin p = loader.load("precise", "edu.proyecto.texto.plugins.PreciseStrategy");
        assertEquals("Scala", p.language());
        assertEquals("precise", p.strategy().id());
        assertTrue(p.strategy().execute("hola mundo").isSuccess());
    }

    @Test
    void aceptaUnaStrategyDeclaradaDirectamenteConGenericos() throws Exception {
        assertEquals("direct", loader.load("direct", FIX + "DirectStrategy").id());
    }

    @Test
    void claseInexistente() {
        assertTrue(failure("x", "no.existe.Plugin").contains("no encontrada"));
    }

    @Test
    void claseQueNoEsStrategy() {
        assertTrue(failure("x", "java.lang.String").contains("no implementa Strategy"));
    }

    @Test
    void clasesAbstractasEInterfacesSeRechazan() {
        assertTrue(failure("abs", FIX + "Abstract").contains("abstracta"));
        assertTrue(failure("x", "edu.proyecto.texto.api.Strategy").contains("abstracta"));
    }

    @Test
    void sinAnotacionPluginInfo() {
        assertTrue(failure("noinfo", FIX + "NoInfo").contains("@PluginInfo"));
    }

    @Test
    void idDeclaradoDistintoDelReal() {
        assertTrue(failure("otro-id", "edu.proyecto.texto.plugins.FastStrategy").contains("≠"));
    }

    @Test
    void idDeLaAnotacionDistintoDelReal() {
        assertTrue(failure("wrong", FIX + "WrongAnnotationId").contains("@PluginInfo(id='otro')"));
    }

    @Test
    void sinConstructorPublico() {
        assertTrue(failure("nopub", FIX + "NoPublicConstructor").contains("constructor público"));
    }

    @Test
    void constructorQueLanzaExcepcion() {
        assertTrue(failure("boom", FIX + "ThrowingConstructor").contains("no arranca"));
    }

    @Test
    void genericosIncorrectos() {
        assertTrue(failure("ints", FIX + "IntStrategy").contains("Strategy<String, TextAnalysis>"));
    }

    @Test
    void elRegistroToleraPluginsRotosYLosReporta() {
        List<AdaptiveConfig.PluginEntry> entries = List.of(
                new AdaptiveConfig.PluginEntry("fast", "edu.proyecto.texto.plugins.FastStrategy"),
                new AdaptiveConfig.PluginEntry("roto", "no.existe.Plugin"));
        PluginRegistry registry = PluginRegistry.load(entries, loader);
        assertTrue(registry.contains("fast"));
        assertFalse(registry.contains("roto"));
        assertEquals(1, registry.loadErrors().size());
        assertEquals(1, registry.all().size());
    }

    @Test
    void todosLosPluginsDelProyectoTienenAnotacionYContratoValido() throws Exception {
        for (String[] p : new String[][]{{"fast", "FastStrategy"}, {"safe", "SafeStrategy"}, {"flaky", "FlakyStrategy"}, {"precise", "PreciseStrategy"}}) {
            Class<?> c = Class.forName("edu.proyecto.texto.plugins." + p[1]);
            assertNotNull(c.getAnnotation(PluginInfo.class), p[1]);
            assertEquals(p[0], loader.load(p[0], c.getName()).id());
        }
    }
}
