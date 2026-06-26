/*
 * Métrica de un plato en el ranking por facturación: monto facturado y participación porcentual sobre el menú.
 */
package com.sabore.postventa;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Plato del ranking por facturación")
public record PlatoFacturacionResponse(
		@Schema(description = "Id del plato", example = "3") long platoId,
		@Schema(description = "Nombre del plato", example = "Chivito al Plato") String nombre,
		@Schema(description = "Monto facturado por el plato (precio unitario x cantidad)", example = "41580.0")
				double facturado,
		@Schema(description = "Participación porcentual sobre el total facturado del menú", example = "28.0")
				double porcentaje) {}
