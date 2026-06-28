/*
 * Vista del local sobre uno de sus clientes: nombre, departamento y cantidad de pedidos entregados.
 */
package com.sabore.usuario.local;

import com.sabore.enums.Departamento;

import io.swagger.v3.oas.annotations.media.Schema;

public record ClienteDelLocalResponse(
		@Schema(description = "Identificador del cliente", example = "42")
		Long clienteId,
		@Schema(description = "Nombre del cliente", example = "Juan")
		String nombre,
		@Schema(description = "Departamento de la dirección del cliente", example = "MONTEVIDEO")
		Departamento departamento,
		@Schema(description = "Cantidad de pedidos en estado ENTREGADO de este cliente en el local", example = "7")
		long cantidadPedidosEntregados) {
}
