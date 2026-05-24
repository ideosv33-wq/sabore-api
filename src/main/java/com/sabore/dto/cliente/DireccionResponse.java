/*
 * DTO de salida para la dirección de un cliente.
 */
package com.sabore.dto.cliente;

import com.sabore.model.enums.Departamento;
import com.sabore.model.Direccion;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Dirección")
public record DireccionResponse(
		Departamento departamento, String localidad, String calle, int numero, Integer apto) {

	public static DireccionResponse from(Direccion direccion) {
		return new DireccionResponse(
				direccion.getDepartamento(),
				direccion.getLocalidad(),
				direccion.getCalle(),
				direccion.getNumero(),
				direccion.getApto());
	}
}
