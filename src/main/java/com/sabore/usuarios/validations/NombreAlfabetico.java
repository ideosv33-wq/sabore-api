/*
 * Anotación Bean Validation: texto alfabético Unicode de 3 a 50 caracteres.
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
@Constraint(validatedBy = NombreAlfabeticoValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface NombreAlfabetico {

	String message() default "Debe contener solo letras y tener entre 3 y 50 caracteres";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
