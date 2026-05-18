/*
 * Marca qué rol(es) de negocio pueden ejecutar un endpoint; SpringDoc lo expone en Swagger (descripción y x-roles).
 */
package com.sabore.config.openapi;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.sabore.usuarios.enums.Rol;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutorizadoPara {

	/**
	 * Roles que pueden invocar la operación con éxito (validación fina en servicio).
	 * Ignorado si {@link #publico()} es true.
	 */
	Rol[] value() default {};

	/** Endpoint accesible sin JWT (ruta pública en SecurityConfig). */
	boolean publico() default false;
}
