/*
 * Valida cadenas numéricas según @SoloDigitos.
 */
package com.sabore.usuarios.validations;

import java.util.regex.Pattern;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class SoloDigitosValidator implements ConstraintValidator<SoloDigitos, String> {

	private Pattern pattern;

	@Override
	public void initialize(SoloDigitos annotation) {
		pattern = Pattern.compile("^\\d{" + annotation.min() + "," + annotation.max() + "}$");
	}

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null) {
			return true;
		}
		return pattern.matcher(value.trim()).matches();
	}
}
