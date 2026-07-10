/*
 * DTO de entrada para realizar un pedido a un local (CU-C4 Realizar pedido).
 * El cliente y los montos se resuelven en el backend; aquí solo viajan local, items y método de pago.
 */
package com.sabore.pedido;

import java.util.List;

import com.sabore.enums.MetodoPago;
import com.sabore.enums.PlataformaPedido;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos para realizar un pedido a un local")
public record NewPedidoDTO(
		@NotNull(message = "Debe indicar el local.")
				@Schema(description = "Id del local al que se realiza el pedido", example = "1")
				Long localId,
		@NotEmpty(message = "Debe agregar al menos un item al pedido.")
				@Valid
				@Schema(description = "Items del pedido (plato y cantidad)")
				List<NewItemPedidoDTO> items,
		@NotNull(message = "Debe indicar el método de pago.")
				@Schema(description = "Método de pago elegido (debe estar aceptado por el local)", example = "MERCADO_PAGO")
				MetodoPago metodoPago,
		@Min(value = 0, message = "La propina no puede ser negativa.")
				@Schema(description = "Propina opcional a sumar al total", example = "20")
				Float propina,
		@Size(max = 100, message = "Las instrucciones superan el límite de 100 caracteres.")
				@Schema(description = "Instrucciones opcionales para el pedido", example = "Timbre roto, golpear puerta")
				String instrucciones,
		@Schema(
				description = "Plataforma que origina el pedido; define las back_urls de Mercado Pago "
						+ "(WEB vuelve al front web, MOBILE vuelve a la app). Por defecto WEB.",
				example = "WEB")
				PlataformaPedido platform) {

	/* Normaliza la plataforma ausente (JSON sin `platform`) a WEB. */
	public NewPedidoDTO {
		if (platform == null) {
			platform = PlataformaPedido.WEB;
		}
	}

	/* Constructor de compatibilidad: pedidos sin plataforma explícita se tratan como WEB. */
	public NewPedidoDTO(
			Long localId,
			List<NewItemPedidoDTO> items,
			MetodoPago metodoPago,
			Float propina,
			String instrucciones) {
		this(localId, items, metodoPago, propina, instrucciones, PlataformaPedido.WEB);
	}
}
