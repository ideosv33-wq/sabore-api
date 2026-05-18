/*
 * DTO de salida de una solicitud de alta de local.
 */
package com.sabore.solicitudes.dto;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import com.sabore.usuarios.enums.EstadoLocal;
import com.sabore.solicitudes.enums.EstadoSolicitud;
import com.sabore.solicitudes.Solicitud;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Solicitud de alta de local")
public record SolicitudResponse(
		@Schema(description = "Id de la solicitud") Long id,
		@Schema(description = "Id del local") Long localId,
		@Schema(description = "Email del local") String email,
		@Schema(description = "Nombre comercial") String nombre,
		@Schema(description = "RUT") String rut,
		@Schema(description = "Estado de la solicitud") EstadoSolicitud estado,
		@Schema(description = "Estado operativo del local") EstadoLocal estaHabilitado,
		@Schema(description = "Descripción") String descripcion,
		@Schema(description = "Fecha de creación (dd/MM/yyyy HH:mm:ss UTC)") Instant creadoEn,
		@Schema(description = "Imágenes adjuntas") List<SolicitudImagenResponse> imagenes) {

	public static SolicitudResponse from(Solicitud solicitud) {
		Long solicitudId = solicitud.getId();
		List<SolicitudImagenResponse> imagenes = solicitud.getImagenes().stream()
				.sorted(Comparator.comparingInt(img -> img.getOrden()))
				.map(img -> SolicitudImagenResponse.from(solicitudId, img))
				.toList();
		return new SolicitudResponse(
				solicitudId,
				solicitud.getLocal().getId(),
				solicitud.getLocal().getEmail(),
				solicitud.getLocal().getNombre(),
				solicitud.getLocal().getRut(),
				solicitud.getEstado(),
				solicitud.getLocal().getEstaHabilitado(),
				solicitud.getDescripcion(),
				solicitud.getCreadoEn(),
				imagenes);
	}
}
