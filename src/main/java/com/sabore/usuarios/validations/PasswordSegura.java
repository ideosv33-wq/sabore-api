/*
 * Anotación Bean Validation: contraseña con longitud y complejidad mínima.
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
@Constraint(validatedBy = PasswordSeguraValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface PasswordSegura {

	String message() default "La contraseña debe tener entre 8 y 32 caracteres e incluir al menos un número, una mayúscula y un símbolo";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
