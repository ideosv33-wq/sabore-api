/*
 * Anotación Bean Validation: texto alfanumérico con longitud configurable.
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
@Constraint(validatedBy = TextoAlfanumericoValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface TextoAlfanumerico {

	int min() default 1;

	int max() default 255;

	String message() default "Debe contener entre {min} y {max} caracteres alfanuméricos";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
