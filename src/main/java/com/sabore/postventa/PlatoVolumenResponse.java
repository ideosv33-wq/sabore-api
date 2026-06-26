/*
 * Métrica de un plato en el ranking por volumen: unidades vendidas y % aproximado vendido con promoción.
 */
package com.sabore.postventa;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Plato del ranking por volumen de unidades vendidas")
public record PlatoVolumenResponse(
		@Schema(description = "Id del plato", example = "1") long platoId,
		@Schema(description = "Nombre del plato", example = "Pizza Muzzarella XL") String nombre,
		@Schema(description = "Unidades vendidas en el período", example = "180") long cantidadVendida,
		@Schema(
						description =
								"Porcentaje aproximado de unidades vendidas con una promoción vigente en la fecha del pedido",
						example = "45.0")
				double porcentajeConPromocion) {}
