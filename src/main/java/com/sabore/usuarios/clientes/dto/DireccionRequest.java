/*
 * DTO de entrada para la dirección embebida de un cliente.
 */
package com.sabore.usuarios.clientes.dto;

import com.sabore.usuarios.enums.Departamento;
import com.sabore.usuarios.clientes.Direccion;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Dirección")
public record DireccionRequest(
		@NotNull @Schema(example = "MONTEVIDEO") Departamento departamento,
		@NotBlank @Schema(example = "Centro") String localidad,
		@NotBlank @Schema(example = "18 de Julio") String calle,
		@NotNull @Schema(example = "1234") Integer numero,
		@NotNull @Schema(example = "501") Integer apto) {

	public Direccion toDireccion() {
		return new Direccion(departamento, localidad.trim(), calle.trim(), numero, apto);
	}
}
