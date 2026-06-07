/*
 * DTO de entrada para una línea del pedido: plato solicitado y cantidad (CU-C4 Realizar pedido).
 */
package com.sabore.pedido;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Línea de un pedido: plato y cantidad solicitada")
public record NewItemPedidoDTO(
		@NotNull(message = "Debe indicar el plato.")
				@Schema(description = "Id del plato del menú del local", example = "1")
				Long platoId,
		@NotNull(message = "Debe indicar la cantidad.")
				@Positive(message = "La cantidad debe ser mayor a cero.")
				@Schema(example = "2")
				Integer cantidad) {
}
