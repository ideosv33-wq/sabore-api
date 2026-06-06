/*
 * DTO de salida tras crear un pedido: estados resultantes y, si el pago es Mercado Pago,
 * el init_point de Checkout Pro para que el cliente continúe el pago (CU-C4 Realizar pedido).
 */
package com.sabore.pedido;

import com.sabore.enums.EstadoPago;
import com.sabore.enums.EstadoPedido;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Resultado de la creación de un pedido")
public record PedidoPagoResponse(
		@Schema(description = "Identificador del pedido creado") Long pedidoId,
		@Schema(description = "Estado del ciclo de vida del pedido") EstadoPedido estadoPedido,
		@Schema(description = "Estado del pago asociado al pedido") EstadoPago estadoPago,
		@Schema(description = "URL de Checkout Pro de Mercado Pago (solo si el método de pago es MERCADO_PAGO)")
				String initPoint) {

	public static PedidoPagoResponse from(Pedido pedido, String initPoint) {
		return new PedidoPagoResponse(
				pedido.getId(),
				pedido.getEstadoPedido(),
				pedido.getEstadoPago(),
				initPoint);
	}
}
