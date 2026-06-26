/*
 * Métrica de densidad de pedidos por rango de distancia (km) entre el cliente y el local.
 */
package com.sabore.postventa;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Cantidad de pedidos agrupados por rango de distancia")
public record DensidadDistanciaResponse(
		@Schema(description = "Rango de distancia en km", example = "2-5") String rango,
		@Schema(description = "Cantidad de pedidos en el rango", example = "280") long cantidad,
		@Schema(description = "Porcentaje sobre el total de pedidos con distancia calculable", example = "52.0")
				double porcentaje) {}
