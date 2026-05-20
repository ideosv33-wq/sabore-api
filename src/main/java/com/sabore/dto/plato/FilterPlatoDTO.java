/*
 * Criterios de filtro para listar platos del menú del local autenticado.
 */
package com.sabore.dto.plato;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Filtros opcionales del menú de platos")
public record FilterPlatoDTO(
		@Schema(description = "Si se indica, solo platos con esa disponibilidad")
				Boolean estaDisponible) {
}
