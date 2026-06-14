/*
 * DTO de entrada para alta de categoría global del catálogo (administrador).
 */
package com.sabore.categoria;

import com.sabore.validation.TextoAlfanumerico;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Datos para alta de categoría del catálogo")
public record NewCategoriaDTO(
		@NotBlank(message = "Debe ingresar un nombre de categoría.")
				@TextoAlfanumerico(min = 3, max = 50, message = "Nombre no válido.")
				@Schema(example = "Bebidas")
				String nombre) {
}
