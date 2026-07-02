package com.sabore.pedido;

import java.time.Instant;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.TipoEventoPedido;

public record EventoCambioPedidoDTO(TipoEventoPedido tipoEventoPedido, Instant fecha, Long idPedido, EstadoPedido nuevoEstado) {}
