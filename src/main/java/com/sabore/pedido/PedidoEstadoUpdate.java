package com.sabore.pedido;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.config.JacksonConfig;
import com.sabore.enums.EstadoPedido;

import java.time.Instant;
import java.time.LocalDateTime;

public record PedidoEstadoUpdate(EstadoPedido estadoPedido, @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS") LocalDateTime fechaEntregaEstimada) {

	/**
	 * Convierte el instante de entrega a hora local de Montevideo preservando el contrato ISO
	 * (yyyy-MM-dd'T'HH:mm:ss.SSS) que consume el canal WebSocket /topic/pedido/*.
	 */
	public PedidoEstadoUpdate(EstadoPedido estadoPedido, Instant fechaEntregaEstimada) {
		this(estadoPedido,
				fechaEntregaEstimada == null
						? null
						: LocalDateTime.ofInstant(fechaEntregaEstimada, JacksonConfig.ZONA_APP));
	}
}
