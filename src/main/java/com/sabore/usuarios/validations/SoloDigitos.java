/*
 * Anotación Bean Validation: cadena compuesta solo por dígitos con longitud configurable.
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
@Constraint(validatedBy = SoloDigitosValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface SoloDigitos {

	int min() default 1;

	int max() default 255;

	String message() default "Debe contener entre {min} y {max} dígitos";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
