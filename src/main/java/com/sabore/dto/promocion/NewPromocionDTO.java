/*
 * DTO de entrada para crear una promoción del local autenticado.
 */
package com.sabore.dto.promocion;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.model.enums.DiaSemana;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Datos para alta de promoción")
public record NewPromocionDTO(
		@NotNull(message = "Debe ingresar la fecha de inicio.")
				@Schema(example = "01/06/2026")
				@JsonFormat(pattern = "dd/MM/yyyy")
				LocalDate fechaInicio,
		@NotNull(message = "Debe ingresar la fecha de fin.")
				@Schema(example = "30/06/2026")
				@JsonFormat(pattern = "dd/MM/yyyy")
				LocalDate fechaFin,
		@Schema(
						example = "VIERNES",
						nullable = true,
						description = "Opcional. Un día de la semana; si se omite o es null, aplica todos los días.")
				DiaSemana diaAplica,
		@NotNull(message = "Debe ingresar el porcentaje de descuento.")
				@Min(value = 1, message = "El porcentaje de descuento debe ser entre 1 y 100.")
				@Max(value = 100, message = "El porcentaje de descuento debe ser entre 1 y 100.")
				@Schema(example = "15")
				Integer porcentajeDescuento) {
}
