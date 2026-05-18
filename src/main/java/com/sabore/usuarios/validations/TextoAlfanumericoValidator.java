/*
 * Valida textos alfanuméricos según @TextoAlfanumerico.
 */
package com.sabore.usuarios.validations;

import java.util.regex.Pattern;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class TextoAlfanumericoValidator implements ConstraintValidator<TextoAlfanumerico, String> {

	private int min;
	private int max;
	private Pattern pattern;

	@Override
	public void initialize(TextoAlfanumerico annotation) {
		min = annotation.min();
		max = annotation.max();
		pattern = Pattern.compile("^[\\p{L}\\p{N} ]{" + min + "," + max + "}$");
	}

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null) {
			return true;
		}
		String trimmed = value.trim();
		return pattern.matcher(trimmed).matches();
	}
}
