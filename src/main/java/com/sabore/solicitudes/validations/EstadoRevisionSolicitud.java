/*
 * Anotación Bean Validation: estado de revisión solo APROBADO o RECHAZADO.
 */
package com.sabore.solicitudes.validations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Documented
@Constraint(validatedBy = EstadoRevisionSolicitudValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface EstadoRevisionSolicitud {

	String message() default "El estado debe ser APROBADO o RECHAZADO";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
