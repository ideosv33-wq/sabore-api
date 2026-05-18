/*
 * Anotación Bean Validation: lista no vacía de métodos de pago sin duplicados.
 */
package com.sabore.usuarios.validations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Documented
@Constraint(validatedBy = ListaMetodosPagoValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ListaMetodosPago {

	String message() default "Debe indicar al menos un método de pago válido y sin duplicados";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
