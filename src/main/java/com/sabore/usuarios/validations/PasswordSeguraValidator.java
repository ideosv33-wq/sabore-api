/*
 * Valida contraseñas según las reglas de @PasswordSegura.
 */
package com.sabore.usuarios.validations;

import java.util.regex.Pattern;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordSeguraValidator implements ConstraintValidator<PasswordSegura, String> {

	private static final Pattern PASSWORD_PATTERN = Pattern.compile(
			"^(?=.*[0-9])(?=.*[A-Z])(?=.*[^A-Za-z0-9\\s]).{8,32}$");

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null) {
			return true;
		}
		return PASSWORD_PATTERN.matcher(value).matches();
	}
}
