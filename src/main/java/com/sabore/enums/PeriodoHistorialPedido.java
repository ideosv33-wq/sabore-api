/*
 * Ventanas de tiempo predefinidas para filtrar el historial de pedidos del cliente.
 */
package com.sabore.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Periodo relativo para acotar pedidos por fecha")
public enum PeriodoHistorialPedido {

	@Schema(description = "Pedidos de las últimos 24 horas")
	ULTIMAS_24_HORAS(1),

	@Schema(description = "Pedidos de los últimos 7 días")
	ULTIMA_SEMANA(7),

	@Schema(description = "Pedidos de los últimos 15 días")
	ULTIMOS_15_DIAS(15),

	@Schema(description = "Pedidos de los últimos 30 días")
	ULTIMO_MES(30),

	@Schema(description = "Pedidos de los últimos 90 días")
	ULTIMOS_3_MESES(90);

	private final int dias;

	PeriodoHistorialPedido(int dias) {
		this.dias = dias;
	}

	/** Cantidad de días corridos hacia atrás desde la fecha actual (inclusive). */
	public int getDias() {
		return dias;
	}
}
