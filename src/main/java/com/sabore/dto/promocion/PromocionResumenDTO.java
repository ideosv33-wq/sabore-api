/*
 * Resumen de promoción embebido en la respuesta de un plato.
 */
package com.sabore.dto.promocion;

import java.time.LocalDate;

import com.sabore.model.Promocion;
import com.sabore.model.enums.DiaSemana;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Promoción asociada a un plato")
public record PromocionResumenDTO(
		Long id,
		LocalDate fechaInicio,
		LocalDate fechaFin,
		@Schema(nullable = true, description = "null = todos los días")
				DiaSemana diaAplica,
		int porcentajeDescuento) {

	public static PromocionResumenDTO from(Promocion promocion) {
		return new PromocionResumenDTO(
				promocion.getId(),
				promocion.getFechaInicio(),
				promocion.getFechaFin(),
				promocion.getDiaAplica(),
				promocion.getPorcentajeDescuento());
	}
}
