/*
 * Punto agregado del mapa de calor de pedidos: coordenadas truncadas y cantidad en el cuadrante.
 */
package com.sabore.postventa;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Punto del mapa de calor de pedidos entregados")
public record MapaPedidosPuntoResponse(
		@Schema(description = "Latitud truncada a 3 decimales (~110 m)", example = "-34.891")
				double latitud,
		@Schema(description = "Longitud truncada a 3 decimales (~110 m)", example = "-56.162")
				double longitud,
		@Schema(description = "Cantidad de pedidos ENTREGADOS en el cuadrante", example = "45")
				long cantidad) {}
