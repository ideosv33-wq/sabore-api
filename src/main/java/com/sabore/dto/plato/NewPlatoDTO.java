/*
 * DTO de entrada para registrar un plato (CU-L2 Crear plato).
 */
package com.sabore.dto.plato;

import java.util.List;

import com.sabore.validation.TextoAlfanumerico;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos para alta de plato en el menú del local")
public record NewPlatoDTO(
		@NotBlank(message = "Debe ingresar un nombre de plato.")
				@TextoAlfanumerico(min = 3, max = 150, message = "Nombre no válido.")
				@Schema(example = "Pizza muzzarella")
				String nombre,
		@NotBlank(message = "Debe ingresar una descripción del plato.")
				@Size(max = 150, message = "Descripción supera límites de caracteres.")
				@Schema(example = "Masa fina con mozzarella y orégano")
				String descripcion,
		@NotNull(message = "Debe ingresar un precio al plato.")
				@Positive(message = "Debe ingresar un precio al plato.")
				@Schema(example = "450.0")
				Float precio,
		@Schema(description = "Por defecto true si se omite", example = "true")
				Boolean estaDisponible,
		@NotEmpty(message = "Debe seleccionar al menos una categoría.")
				@Schema(description = "Ids de categorías globales existentes en BD", example = "[1, 2]")
				List<Long> categoriaIds,
		@Schema(description = "Ids de promociones del local (opcional)", example = "[1]")
				List<Long> promocionIds) {
}
