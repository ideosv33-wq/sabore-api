/*
 * DTO de salida con los datos de una línea del pedido (plato, cantidad y precio congelado).
 */
package com.sabore.pedido;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Línea de un pedido")
public record ItemPedidoResponse(
		@Schema(description = "Id del plato") Long platoId,
		@Schema(description = "Nombre del plato al momento del pedido") String nombrePlato,
		@Schema(description = "Cantidad solicitada") int cantidad,
		@Schema(description = "Precio unitario congelado al momento del pedido") float precioUnitario,
		@Schema(description = "Subtotal de la línea (cantidad × precio unitario)") float subtotal) {

	public static ItemPedidoResponse from(ItemPedido item) {
		return new ItemPedidoResponse(
				item.getPlato().getId(),
				item.getPlato().getNombre(),
				item.getCantidad(),
				item.getPrecioUnitario(),
				item.getCantidad() * item.getPrecioUnitario());
	}
}
