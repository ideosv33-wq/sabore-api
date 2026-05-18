/*
 * Anotación Bean Validation: RUT uruguayo de exactamente 12 dígitos.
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
@Constraint(validatedBy = RutDoceDigitosValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface RutDoceDigitos {

	String message() default "El RUT debe tener exactamente 12 dígitos";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
