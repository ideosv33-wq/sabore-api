/*
 * DTO de salida con el detalle de un pedido del cliente: items, montos calculados, método de pago y estados.
 */
package com.sabore.pedido;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.enums.EstadoPago;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.MetodoPago;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Detalle de un pedido del cliente")
public record PedidoResponse(
		@Schema(description = "Identificador del pedido") Long id,
		@Schema(description = "Id del local al que se realizó el pedido") Long localId,
		@Schema(description = "Nombre comercial del local") String nombreLocal,
		@Schema(description = "Fecha y hora del pedido")
				@JsonFormat(pattern = "dd/MM/yyyy HH:mm:ss", timezone = "America/Montevideo") Instant fecha,
		@Schema(description = "Items del pedido") List<ItemPedidoResponse> items,
		@Schema(description = "Suma de los items del pedido") float subtotal,
		@Schema(description = "Costo de envío calculado por distancia") float costoEnvio,
		@Schema(description = "Monto del cupón aplicado") float cuponAplicado,
		@Schema(description = "Propina incluida en el total") float propina,
		@Schema(description = "Instrucciones del pedido") String instrucciones,
		@Schema(description = "Total a pagar (subtotal + envío + propina − cupón)") float total,
		@Schema(description = "Método de pago elegido") MetodoPago metodoPago,
		@Schema(description = "Estado del ciclo de vida del pedido") EstadoPedido estadoPedido,
		@Schema(description = "Estado del pago asociado al pedido") EstadoPago estadoPago,
		@Schema(description = "Fecha estimada de entrega") @JsonFormat(pattern = "dd/MM/yyyy HH:mm:ss", timezone = "America/Montevideo") Instant fechaEntregaEstimada) {

	public static PedidoResponse from(Pedido pedido) {
		List<ItemPedidoResponse> itemsDto = pedido.getItems().stream()
				.map(ItemPedidoResponse::from)
				.toList();
		return new PedidoResponse(
				pedido.getId(),
				pedido.getLocal().getId(),
				pedido.getLocal().getNombre(),
				pedido.getFecha(),
				itemsDto,
				pedido.getSubtotal(),
				pedido.getCostoEnvio(),
				pedido.getCuponAplicado(),
				pedido.getPropina(),
				pedido.getInstrucciones(),
				pedido.getTotal(),
				pedido.getMetodoPago(),
				pedido.getEstadoPedido(),
				pedido.getEstadoPago(),
				pedido.getFechaEntregaEstimada());
	}
}
