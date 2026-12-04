package edu.proyecto.texto.api;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Metadatos de un plugin, leídos por Reflection al cargarlo.
 * Un plugin sin esta anotación es rechazado por el {@code PluginLoader}.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface PluginInfo {
    /** Debe coincidir con {@link Strategy#id()} y con el id declarado en la configuración. */
    String id();

    String description() default "";

    String version() default "1.0.0";

    /** Lenguaje de implementación (informativo). */
    String language() default "Java";
}
