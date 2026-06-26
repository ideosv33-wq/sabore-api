/*
 * Calificación global del local autenticado: promedio (1 a 5, 1 decimal) de las
 * calificaciones recibidas (CLIENTE_A_LOCAL) y la cantidad considerada.
 */
package com.sabore.calificacion;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Calificación global del local (promedio de calificaciones recibidas)")
public record CalificacionGlobalResponse(
		@Schema(description = "Promedio de 1 a 5 con 1 decimal; 0.0 si no tiene calificaciones", example = "4.8")
				double calificacionGlobal,
		@Schema(description = "Cantidad de calificaciones recibidas consideradas", example = "37")
				long cantidadCalificaciones) {}
