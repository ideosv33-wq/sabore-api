package com.sabore.pedido;


import com.sabore.enums.TipoEventoPedido;

public record EventoNuevoPedidoDTO(TipoEventoPedido tipo, PedidoResponse pedido) {}
