/*
 * DTO de salida resumido de una solicitud para el listado del administrador.
 */
package com.sabore.dto.solicitud;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.model.Solicitud;
import com.sabore.model.enums.EstadoSolicitud;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Resumen de solicitud de habilitación para bandeja del administrador")
public record SolicitudResumenResponse(
		@Schema(description = "Identificador de la solicitud") Long id,
		@Schema(description = "Estado de la solicitud") EstadoSolicitud estado,
		@JsonFormat(pattern = "dd/MM/yyyy HH:mm:ss", timezone = "UTC")
				@Schema(description = "Fecha de creación")
				Instant creadoEn,
		@Schema(description = "Identificador del local solicitante") Long localId,
		@Schema(description = "Nombre comercial del local") String nombre,
		@Schema(description = "Correo del local") String email,
		@Schema(description = "RUT del local") String rut) {

	public static SolicitudResumenResponse from(Solicitud solicitud) {
		var local = solicitud.getLocal();
		return new SolicitudResumenResponse(
				solicitud.getId(),
				solicitud.getEstado(),
				solicitud.getCreadoEn(),
				local.getId(),
				local.getNombre(),
				local.getEmail(),
				local.getRut());
	}
}
