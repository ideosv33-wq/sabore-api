/*
 * DTO de salida con el estado de la solicitud de habilitación del local autenticado.
 */
package com.sabore.solicitud;

import com.sabore.enums.EstadoSolicitud;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Estado de la solicitud de habilitación del local autenticado")
public record EstadoSolicitudLocalResponse(
		@Schema(description = "Estado de la solicitud") EstadoSolicitud estado) {
}
