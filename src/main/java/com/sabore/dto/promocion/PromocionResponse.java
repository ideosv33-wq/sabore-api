/*
 * DTO de salida de una promoción de un local.
 */
package com.sabore.dto.promocion;

import java.time.LocalDate;

import com.sabore.model.Promocion;
import com.sabore.model.enums.DiaSemana;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Promoción de un local")
public record PromocionResponse(
		Long id,
		Long localId,
		LocalDate fechaInicio,
		LocalDate fechaFin,
		@Schema(nullable = true, description = "null = la promoción aplica todos los días en el rango de fechas")
				DiaSemana diaAplica,
		int porcentajeDescuento) {

	public static PromocionResponse from(Promocion promocion) {
		return new PromocionResponse(
				promocion.getId(),
				promocion.getLocal().getId(),
				promocion.getFechaInicio(),
				promocion.getFechaFin(),
				promocion.getDiaAplica(),
				promocion.getPorcentajeDescuento());
	}
}
