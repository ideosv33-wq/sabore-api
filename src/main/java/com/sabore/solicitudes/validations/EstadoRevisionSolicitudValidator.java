/*
 * Valida que el estado de revisión sea APROBADO o RECHAZADO.
 */
package com.sabore.solicitudes.validations;

import com.sabore.solicitudes.enums.EstadoSolicitud;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class EstadoRevisionSolicitudValidator implements ConstraintValidator<EstadoRevisionSolicitud, EstadoSolicitud> {

	@Override
	public boolean isValid(EstadoSolicitud value, ConstraintValidatorContext context) {
		if (value == null) {
			return true;
		}
		return value == EstadoSolicitud.APROBADO || value == EstadoSolicitud.RECHAZADO;
	}
}
