package com.sabore.pedido;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.enums.EstadoPedido;

import java.time.LocalDateTime;

public record PedidoEstadoUpdate(EstadoPedido estadoPedido, @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS") LocalDateTime fechaEntregaEstimada) {
}
