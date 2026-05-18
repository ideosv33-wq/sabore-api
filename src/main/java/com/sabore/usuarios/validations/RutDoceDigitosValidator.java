/*
 * Valida RUT de 12 dígitos según @RutDoceDigitos.
 */
package com.sabore.usuarios.validations;

import java.util.regex.Pattern;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class RutDoceDigitosValidator implements ConstraintValidator<RutDoceDigitos, String> {

	private static final Pattern RUT_PATTERN = Pattern.compile("^\\d{12}$");

	@Override
	public boolean isValid(String value, ConstraintValidatorContext context) {
		if (value == null) {
			return true;
		}
		return RUT_PATTERN.matcher(value.trim()).matches();
	}
}
