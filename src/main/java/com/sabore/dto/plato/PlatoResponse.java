/*
 * DTO de salida con los datos públicos de un plato del menú.
 */
package com.sabore.dto.plato;

import java.util.Comparator;
import java.util.List;

import com.sabore.dto.categoria.CategoriaResponse;
import com.sabore.dto.promocion.PromocionResumenDTO;
import com.sabore.model.Categoria;
import com.sabore.model.Plato;
import com.sabore.model.Promocion;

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
		String imagenUrl,
		List<CategoriaResponse> categorias,
		List<PromocionResumenDTO> promociones) {

	public static PlatoResponse from(Plato plato) {
		return from(plato, null);
	}

	public static PlatoResponse from(Plato plato, String imagenUrl) {
		String path = plato.getRutaImagen();
		String resolvedUrl = imagenUrl;
		if (resolvedUrl == null && path != null && !path.isBlank()) {
			resolvedUrl = "/locales/yo/platos/" + plato.getId() + "/imagen";
		}
		List<CategoriaResponse> categoriasDto = plato.getCategorias().stream()
				.sorted(Comparator.comparing(Categoria::getNombre))
				.map(CategoriaResponse::from)
				.toList();
		List<PromocionResumenDTO> promocionesDto = plato.getPromociones().stream()
				.sorted(Comparator.comparing(Promocion::getFechaInicio).thenComparing(Promocion::getId))
				.map(PromocionResumenDTO::from)
				.toList();
		return new PlatoResponse(
				plato.getId(),
				plato.getLocal().getId(),
				plato.getNombre(),
				plato.getDescripcion(),
				plato.getPrecio(),
				plato.isEstaDisponible(),
				path,
				resolvedUrl,
				categoriasDto,
				promocionesDto);
	}
}
