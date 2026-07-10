/*
 * Evento WebSocket de cambio del estado de pago de un pedido, emitido a /topic/pedido/{id}.
 * Lo publican tanto la confirmación manual (confirmar-pago) como el webhook de Mercado Pago,
 * para que el front actualice en tiempo real sin depender de que el usuario vuelva del navegador.
 */
package com.sabore.pedido;

import com.sabore.enums.EstadoPago;
import com.sabore.enums.EstadoPedido;

public record PedidoPagoEstadoUpdate(EstadoPago estadoPago, EstadoPedido estadoPedido) {

	public static PedidoPagoEstadoUpdate from(Pedido pedido) {
		return new PedidoPagoEstadoUpdate(pedido.getEstadoPago(), pedido.getEstadoPedido());
	}
}
