/*
 * Repositorio JPA de pedidos realizados por clientes a locales (CU-C4 Realizar pedido).
 * Consultas acotadas al cliente autenticado, con carga de items para el mapeo a DTO.
 */
package com.sabore.pedido;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.sabore.enums.EstadoPago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sabore.enums.EstadoPedido;

public interface PedidoRepository extends JpaRepository<Pedido, Long>, PedidoRepositoryCustom {

	@Query(
			"""
			SELECT DISTINCT p FROM Pedido p
			JOIN FETCH p.local
			LEFT JOIN FETCH p.items i
			LEFT JOIN FETCH i.plato
			WHERE p.id = :id AND p.cliente.id = :clienteId
			""")
	Optional<Pedido> findByIdAndClienteId(@Param("id") Long id, @Param("clienteId") Long clienteId);

	@Query(
			"""
			SELECT DISTINCT p FROM Pedido p
			JOIN FETCH p.local
			LEFT JOIN FETCH p.items i
			LEFT JOIN FETCH i.plato
			WHERE p.cliente.id = :clienteId
				AND (:estadoPedido IS NULL OR p.estadoPedido = :estadoPedido)
			ORDER BY p.fecha DESC
			""")
	List<Pedido> findByClienteIdAndEstadoPedido(
			@Param("clienteId") Long clienteId, @Param("estadoPedido") EstadoPedido estadoPedido);

	@Query(
			"""
			SELECT DISTINCT p FROM Pedido p
			JOIN FETCH p.local
			LEFT JOIN FETCH p.items i
			LEFT JOIN FETCH i.plato
			WHERE p.local.id = :localId
				AND (:estadoPedido IS NULL OR p.estadoPedido = :estadoPedido)
				AND p.estadoPago = :estadoPago
			ORDER BY p.fecha DESC
			""")
	List<Pedido> findByLocalIdAndEstadoPedido(
			@Param("localId") Long localId,
			@Param("estadoPedido") EstadoPedido estadoPedido,
			@Param("estadoPago") EstadoPago estadoPago);


	@Query(
			"SELECT count(p) > 0 " +
			"FROM Pedido p " +
			"WHERE p.cliente.id = :idCliente AND p.local.id = :idLocal AND p.estadoPedido = :estadoPedido"
	)
	boolean clienteTienePedidoEntregadoLocal(@Param("idCliente") Long idCliente,
										   				@Param("idLocal") Long idLocal,
														@Param("estadoPedido") EstadoPedido estadoPedido);

	List<Pedido> findByClienteIdAndEstadoPedidoIn(Long clienteId, Collection<EstadoPedido> estados);

	List<Pedido> findByLocalIdAndEstadoPedidoIn(Long localId, Collection<EstadoPedido> estados);

	Optional<Pedido> findByIdAndLocalId(Long id, Long localId);

}
