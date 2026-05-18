/*
 * Anotación Bean Validation: cédula uruguaya de 7 u 8 dígitos numéricos.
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
@Constraint(validatedBy = CiUruguayaValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface CiUruguaya {

	String message() default "La cédula debe tener 7 u 8 dígitos numéricos";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
