/*
 * DTO de salida: referencia a una imagen de solicitud.
 */
package com.sabore.solicitudes.dto;

import com.sabore.solicitudes.SolicitudImagen;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Imagen de producto en la solicitud (no avatar de usuario)")
public record SolicitudImagenResponse(
		@Schema(description = "Orden de la imagen de producto (0-based)") int orden,
		@Schema(description = "URL para descargar la imagen de producto") String url) {

	public static SolicitudImagenResponse from(SolicitudImagen imagen) {
		return new SolicitudImagenResponse(
				imagen.getOrden(),
				"/media/locales/solicitudes/" + imagen.getSolicitud().getId() + "/imagenes/" + imagen.getOrden());
	}

	public static SolicitudImagenResponse from(Long solicitudId, SolicitudImagen imagen) {
		return new SolicitudImagenResponse(
				imagen.getOrden(),
				"/media/locales/solicitudes/" + solicitudId + "/imagenes/" + imagen.getOrden());
	}
}
