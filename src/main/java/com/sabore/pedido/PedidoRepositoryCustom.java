/*
 * Consultas personalizadas del repositorio de pedidos (historial filtrado y paginado).
 */
package com.sabore.pedido;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.sabore.enums.EstadoPedido;

public interface PedidoRepositoryCustom {

	/**
	 * Lista pedidos del cliente con filtros opcionales por estado, fecha mínima y nombre del local.
	 * Orden: fecha descendente.
	 */
	Page<Pedido> findByClienteWithFilters(
			Long clienteId,
			EstadoPedido estadoPedido,
			LocalDateTime fechaDesde,
			String nombreLocal,
			Pageable pageable);

	Page<Pedido> findByLocalWithFilters(
			Long localId,
			EstadoPedido estadoPedido,
			LocalDateTime fechaDesde,
			String nombreCliente,
			Pageable pageable);
}
