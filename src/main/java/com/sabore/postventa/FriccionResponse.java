/*
 * Métrica de fricción operativa del local: pedidos rechazados y reclamos sobre el total de pedidos no cancelados.
 */
package com.sabore.postventa;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Fricción operativa: rechazos y reclamos sobre el total de pedidos no cancelados")
public record FriccionResponse(
		@Schema(description = "Total de pedidos del local con estado distinto de CANCELADO", example = "540")
				long totalPedidos,
		@Schema(description = "Pedidos rechazados por el local", example = "18") long rechazados,
		@Schema(description = "Porcentaje de rechazados sobre el total", example = "3.33") double porcentajeRechazados,
		@Schema(description = "Reclamos recibidos sobre pedidos del local", example = "12") long reclamos,
		@Schema(description = "Porcentaje de reclamos sobre el total", example = "2.22") double porcentajeReclamos) {}
