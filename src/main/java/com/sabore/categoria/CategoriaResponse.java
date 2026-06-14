/*
 * DTO de salida de una categoría global del catálogo.
 */
package com.sabore.categoria;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Categoría del catálogo")
public record CategoriaResponse(Long id, String nombre, boolean activa) {

	public static CategoriaResponse from(Categoria categoria) {
		return new CategoriaResponse(categoria.getId(), categoria.getNombre(), categoria.isActiva());
	}
}
