/*
 * Consultas personalizadas del repositorio de pedidos (historial filtrado y paginado).
 */
package com.sabore.pedido;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.sabore.enums.ClienteDelLocalOrdenamiento;
import com.sabore.enums.EstadoPedido;
import com.sabore.usuario.local.ClienteDelLocalResponse;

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

	/**
	 * Lista los clientes con al menos un pedido ENTREGADO en el local, con su cantidad de pedidos
	 * entregados. Filtros opcionales: departamento (centinela "" = sin filtro) y rango de cantidad
	 * (cotas min exclusiva / max inclusiva). Ordena por nombre o cantidad según {@code orden}.
	 */
	Page<ClienteDelLocalResponse> findClientesDelLocal(
			Long localId,
			String departamento,
			long min,
			long max,
			ClienteDelLocalOrdenamiento orden,
			Pageable pageable);
}
