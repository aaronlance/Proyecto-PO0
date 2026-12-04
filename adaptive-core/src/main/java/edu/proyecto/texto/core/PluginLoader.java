package edu.proyecto.texto.core;

import edu.proyecto.texto.api.AbstractTextStrategy;
import edu.proyecto.texto.api.PluginInfo;
import edu.proyecto.texto.api.Strategy;
import edu.proyecto.texto.api.TextAnalysis;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

/**
 * Descubre, valida y construye plugins con Java Reflection.
 *
 * <p>Pasos: (1) {@code Class.forName}; (2) verifica que sea una clase pública y concreta;
 * (3) verifica que implemente {@code Strategy<String, TextAnalysis>}; (4) lee la anotación
 * {@link PluginInfo}; (5) exige constructor público sin argumentos; (6) instancia; (7) comprueba que
 * el id declarado coincida con {@code Strategy.id()} y con la anotación. El núcleo nunca nombra una clase concreta.</p>
 */
public final class PluginLoader {

    /** Carga un plugin por nombre de clase y valida que cumpla el contrato. */
    @SuppressWarnings("unchecked")
    public LoadedPlugin load(String declaredId, String className) throws PluginLoadException {
        Class<?> clazz = findClass(className);

        int mod = clazz.getModifiers();
        if (clazz.isInterface() || Modifier.isAbstract(mod)) {
            throw new PluginLoadException(className + " es abstracta o interfaz: no se puede instanciar");
        }
        if (!Modifier.isPublic(mod)) {
            throw new PluginLoadException(className + " debe ser pública");
        }
        if (!Strategy.class.isAssignableFrom(clazz)) {
            throw new PluginLoadException(className + " no implementa Strategy");
        }
        if (!isTextStrategy(clazz)) {
            throw new PluginLoadException(className + " no es una Strategy<String, TextAnalysis>");
        }

        PluginInfo info = clazz.getAnnotation(PluginInfo.class);
        if (info == null) {
            throw new PluginLoadException(className + " no tiene la anotación @PluginInfo");
        }

        Strategy<String, TextAnalysis> strategy;
        try {
            Constructor<?> ctor = clazz.getConstructor();
            strategy = (Strategy<String, TextAnalysis>) ctor.newInstance();
        } catch (NoSuchMethodException e) {
            throw new PluginLoadException(className + " necesita un constructor público sin argumentos", e);
        } catch (InvocationTargetException e) {
            throw new PluginLoadException("El constructor de " + className + " lanzó una excepción: " + e.getCause(), e);
        } catch (ReflectiveOperationException e) {
            throw new PluginLoadException("No se pudo instanciar " + className, e);
        }

        if (!strategy.id().equals(declaredId)) {
            throw new PluginLoadException("Id declarado '" + declaredId + "' ≠ id real '" + strategy.id() + "' en " + className);
        }
        if (!info.id().equals(strategy.id())) {
            throw new PluginLoadException("@PluginInfo(id='" + info.id() + "') ≠ id real '" + strategy.id() + "' en " + className);
        }
        return new LoadedPlugin(declaredId, className, info.version(), info.language(), info.description(), strategy);
    }

    private static Class<?> findClass(String className) throws PluginLoadException {
        try {
            return Class.forName(className);
        } catch (ClassNotFoundException e) {
            throw new PluginLoadException("Clase no encontrada: " + className, e);
        } catch (LinkageError e) {
            throw new PluginLoadException("Clase inválida o con dependencias faltantes: " + className, e);
        }
    }

    /** ¿La clase es una Strategy&lt;String, TextAnalysis&gt;? (hereda de la base abstracta o la declara con genéricos). */
    static boolean isTextStrategy(Class<?> clazz) {
        if (AbstractTextStrategy.class.isAssignableFrom(clazz)) return true;
        for (Type t : clazz.getGenericInterfaces()) {
            if (t instanceof ParameterizedType p && p.getRawType() == Strategy.class) {
                Type[] args = p.getActualTypeArguments();
                return args.length == 2 && args[0] == String.class && args[1] == TextAnalysis.class;
            }
        }
        Class<?> parent = clazz.getSuperclass();
        return parent != null && parent != Object.class && isTextStrategy(parent);
    }
}
