/*
 * Criterios de filtro para listar los pedidos del cliente autenticado.
 */
package com.sabore.pedido;

import com.sabore.enums.EstadoPedido;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Filtros opcionales del historial de pedidos del cliente")
public record FilterPedidoDTO(
		@Schema(description = "Si se indica, solo pedidos en ese estado")
				EstadoPedido estadoPedido) {
}
