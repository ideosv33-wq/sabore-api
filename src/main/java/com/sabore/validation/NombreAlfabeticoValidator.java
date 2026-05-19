/*
 * Valida nombres y apellidos según @NombreAlfabetico.
 */
package com.sabore.validation;

import java.util.regex.Pattern;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class NombreAlfabeticoValidator implements ConstraintValidator<NombreAlfabetico, String> {

	private static final Pattern NOMBRE_PATTERN = Pattern.compile("^[\\p{L}]{3,50}$");

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null) {
			return true;
		}
		return NOMBRE_PATTERN.matcher(value).matches();
	}
}
