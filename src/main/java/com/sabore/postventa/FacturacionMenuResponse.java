/*
 * Respuesta de la métrica de facturación: totales del período y ranking de platos por facturación.
 */
package com.sabore.postventa;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Facturación del local: totales y ranking de platos")
public record FacturacionMenuResponse(
		@Schema(
						description =
								"Suma de los montos totales de los pedidos (incluye envío, propina y cupón) ENVIADO/ENTREGADO",
						example = "165000.0")
				double totalFacturadoPedidos,
		@Schema(
						description = "Suma de las líneas del menú (precio unitario x cantidad) ENVIADO/ENTREGADO",
						example = "148500.0")
				double totalFacturadoMenu,
		@Schema(description = "Ranking de platos por facturación") List<PlatoFacturacionResponse> platos) {}
