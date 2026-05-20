/*
 * DTO de salida con los datos públicos de un plato del menú.
 */
package com.sabore.dto.plato;

import com.sabore.model.Plato;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Plato del menú de un local")
public record PlatoResponse(
		Long id,
		Long localId,
		String nombre,
		String descripcion,
		float precio,
		boolean estaDisponible,
		String rutaImagen,
		String imagenUrl) {

	public static PlatoResponse from(Plato plato) {
		return from(plato, null);
	}

	public static PlatoResponse from(Plato plato, String imagenUrl) {
		String path = plato.getRutaImagen();
		String resolvedUrl = imagenUrl;
		if (resolvedUrl == null && path != null && !path.isBlank()) {
			resolvedUrl = "/locales/yo/platos/" + plato.getId() + "/imagen";
		}
		return new PlatoResponse(
				plato.getId(),
				plato.getLocal().getId(),
				plato.getNombre(),
				plato.getDescripcion(),
				plato.getPrecio(),
				plato.isEstaDisponible(),
				path,
				resolvedUrl);
	}
}
