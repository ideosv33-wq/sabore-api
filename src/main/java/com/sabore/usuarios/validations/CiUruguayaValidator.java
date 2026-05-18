/*
 * Valida cédulas uruguayas según @CiUruguaya.
 */
package com.sabore.usuarios.validations;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CiUruguayaValidator implements ConstraintValidator<CiUruguaya, Long> {

	@Override
	public boolean isValid(Long value, ConstraintValidatorContext context) {
		if (value == null) {
			return true;
		}
		String digits = value.toString();
		return digits.matches("\\d{7,8}");
	}
}
