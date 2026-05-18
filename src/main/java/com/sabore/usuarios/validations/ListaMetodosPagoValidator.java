/*
 * Valida listas de MetodoPago según @ListaMetodosPago.
 */
package com.sabore.usuarios.validations;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.sabore.usuarios.enums.MetodoPago;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ListaMetodosPagoValidator implements ConstraintValidator<ListaMetodosPago, List<MetodoPago>> {

	@Override
	public boolean isValid(List<MetodoPago> value, ConstraintValidatorContext context) {
		if (value == null) {
			return true;
		}
		if (value.isEmpty()) {
			return false;
		}
		Set<MetodoPago> seen = new HashSet<>();
		for (MetodoPago metodo : value) {
			if (metodo == null || !seen.add(metodo)) {
				return false;
			}
		}
		return true;
	}
}
