/*
 * DTO de entrada para actualizar un plato del menú del local autenticado.
 */
package com.sabore.dto.plato;

import java.util.List;

import com.sabore.validation.TextoAlfanumerico;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Schema(description = "Actualización parcial de plato")
public record UpdatePlatoDTO(
		@TextoAlfanumerico(min = 3, max = 150, message = "Nombre no válido.")
				@Schema(example = "Pizza muzzarella")
				String nombre,
		@Size(max = 150, message = "Descripción supera límites de caracteres.")
				@Schema(example = "Masa fina con mozzarella y orégano")
				String descripcion,
		@Positive(message = "Debe ingresar un precio al plato.")
				@Schema(example = "450.0")
				Float precio,
		@Schema(example = "true")
				Boolean estaDisponible,
		@Schema(description = "Reemplaza categorías si se envía (mínimo 1 id; validado en servicio)")
				List<Long> categoriaIds,
		@Schema(description = "Reemplaza promociones si se envía (lista vacía quita todas)")
				List<Long> promocionIds) {
}
