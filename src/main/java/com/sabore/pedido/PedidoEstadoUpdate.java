package com.sabore.pedido;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.config.JacksonConfig;
import com.sabore.enums.EstadoPedido;

import java.time.Instant;
import java.time.LocalDateTime;

public record PedidoEstadoUpdate(EstadoPedido estadoPedido, @JsonFormat(pattern = "dd/MM/yyyy HH:mm:ss") LocalDateTime fechaEntregaEstimada) {

	/**
	 * Convierte el instante de entrega a hora local de Montevideo con el formato dd/MM/yyyy HH:mm:ss,
	 * el mismo que usan el resto de los DTOs (PedidoResponse, eventos de /topic/local) para mantener
	 * un único contrato de fecha en todo el canal WebSocket.
	 */
	public PedidoEstadoUpdate(EstadoPedido estadoPedido, Instant fechaEntregaEstimada) {
		this(estadoPedido,
				fechaEntregaEstimada == null
						? null
						: LocalDateTime.ofInstant(fechaEntregaEstimada, JacksonConfig.ZONA_APP));
	}
}
