/*
 * Repositorio de consultas agregadas para métricas del local: mapa de calor, ranking de platos
 * (volumen y facturación), densidad por distancia y fricción operativa.
 */
package com.sabore.postventa;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import com.sabore.plato.Plato;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
public class MetricasRepository {

	/* Estados que representan una venta concretada (aceptada por el local). */
	private static final String ESTADOS_VENTA = "('ENVIADO','ENTREGADO')";

	private static final String SQL_MAPA_PEDIDOS_POSTGRES =
			"""
			SELECT
			    TRUNC(CAST(c.lat AS numeric), 3) AS latitud,
			    TRUNC(CAST(c.lon AS numeric), 3) AS longitud,
			    COUNT(p.id) AS cantidad
			FROM pedidos p
			INNER JOIN clientes c ON p.cliente_id = c.id
			WHERE p.local_id = :localId
			  AND p.estado_pedido = 'ENTREGADO'
			  AND p.fecha >= :inicio
			  AND p.fecha < :fin
			  AND c.lat IS NOT NULL
			  AND c.lon IS NOT NULL
			GROUP BY
			    TRUNC(CAST(c.lat AS numeric), 3),
			    TRUNC(CAST(c.lon AS numeric), 3)
			""";

	private static final String SQL_MAPA_PEDIDOS_H2 =
			"""
			SELECT
			    TRUNCATE(CAST(c.lat AS DECIMAL(10, 6)), 3) AS latitud,
			    TRUNCATE(CAST(c.lon AS DECIMAL(10, 6)), 3) AS longitud,
			    COUNT(p.id) AS cantidad
			FROM pedidos p
			INNER JOIN clientes c ON p.cliente_id = c.id
			WHERE p.local_id = :localId
			  AND p.estado_pedido = 'ENTREGADO'
			  AND p.fecha >= :inicio
			  AND p.fecha < :fin
			  AND c.lat IS NOT NULL
			  AND c.lon IS NOT NULL
			GROUP BY
			    TRUNCATE(CAST(c.lat AS DECIMAL(10, 6)), 3),
			    TRUNCATE(CAST(c.lon AS DECIMAL(10, 6)), 3)
			""";

	/* Ventas por plato y día (pre-agregado para acotar filas al calcular % de promoción en Java). */
	private static final String SQL_VENTAS_POR_PLATO_DIA =
			"""
			SELECT it.plato_id, pl.nombre, CAST(p.fecha AS DATE) AS dia, SUM(it.cantidad) AS cantidad
			FROM items_pedido it
			INNER JOIN pedidos p ON it.pedido_id = p.id
			INNER JOIN platos pl ON it.plato_id = pl.id
			WHERE p.local_id = :localId
			  AND p.estado_pedido IN """
					+ ESTADOS_VENTA
					+ """
			  AND p.fecha >= :inicio
			  AND p.fecha < :fin
			GROUP BY it.plato_id, pl.nombre, CAST(p.fecha AS DATE)
			""";

	/* Facturación por plato (suma de líneas: precio unitario x cantidad). */
	private static final String SQL_FACTURACION_POR_PLATO =
			"""
			SELECT it.plato_id, pl.nombre, SUM(it.precio_unitario * it.cantidad) AS facturado
			FROM items_pedido it
			INNER JOIN pedidos p ON it.pedido_id = p.id
			INNER JOIN platos pl ON it.plato_id = pl.id
			WHERE p.local_id = :localId
			  AND p.estado_pedido IN """
					+ ESTADOS_VENTA
					+ """
			  AND p.fecha >= :inicio
			  AND p.fecha < :fin
			GROUP BY it.plato_id, pl.nombre
			""";

	/* Suma de los montos totales de pedidos (incluye envío, propina y cupón). */
	private static final String SQL_TOTAL_FACTURADO_PEDIDOS =
			"""
			SELECT COALESCE(SUM(p.total), 0)
			FROM pedidos p
			WHERE p.local_id = :localId
			  AND p.estado_pedido IN """
					+ ESTADOS_VENTA
					+ """
			  AND p.fecha >= :inicio
			  AND p.fecha < :fin
			""";

	/* Densidad de pedidos por rango de distancia (haversine cliente-local, en km). */
	private static final String SQL_DENSIDAD_DISTANCIA =
			"""
			SELECT rango, COUNT(*) AS cantidad FROM (
			  SELECT CASE
			    WHEN dist < 2 THEN '0-2'
			    WHEN dist < 5 THEN '2-5'
			    WHEN dist < 10 THEN '5-10'
			    ELSE '10+'
			  END AS rango
			  FROM (
			    SELECT (6371 * acos(LEAST(1.0,
			        cos(radians(l.lat)) * cos(radians(c.lat)) *
			        cos(radians(c.lon) - radians(l.lon)) +
			        sin(radians(l.lat)) * sin(radians(c.lat))
			    ))) AS dist
			    FROM pedidos p
			    INNER JOIN clientes c ON p.cliente_id = c.id
			    INNER JOIN locales l ON p.local_id = l.id
			    WHERE p.local_id = :localId
			      AND p.estado_pedido IN """
					+ ESTADOS_VENTA
					+ """
			      AND p.fecha >= :inicio
			      AND p.fecha < :fin
			      AND c.lat IS NOT NULL AND c.lon IS NOT NULL
			      AND l.lat IS NOT NULL AND l.lon IS NOT NULL
			  ) d
			) b
			GROUP BY rango
			""";

	/* Total de pedidos del local con estado distinto de CANCELADO. */
	private static final String SQL_COUNT_NO_CANCELADOS =
			"""
			SELECT COUNT(*) FROM pedidos p
			WHERE p.local_id = :localId
			  AND p.estado_pedido <> 'CANCELADO'
			  AND p.fecha >= :inicio
			  AND p.fecha < :fin
			""";

	/* Conteo de pedidos del local en un estado concreto. */
	private static final String SQL_COUNT_POR_ESTADO =
			"""
			SELECT COUNT(*) FROM pedidos p
			WHERE p.local_id = :localId
			  AND p.estado_pedido = :estado
			  AND p.fecha >= :inicio
			  AND p.fecha < :fin
			""";

	/* Conteo de reclamos sobre pedidos del local en el período (por fecha del pedido). */
	private static final String SQL_COUNT_RECLAMOS =
			"""
			SELECT COUNT(*) FROM reclamos r
			INNER JOIN pedidos p ON r.pedido_id = p.id
			WHERE p.local_id = :localId
			  AND p.fecha >= :inicio
			  AND p.fecha < :fin
			""";

	@PersistenceContext
	private EntityManager em;

	@Value("${spring.datasource.url:}")
	private String datasourceUrl;

	@SuppressWarnings("unchecked")
	public List<Object[]> findMapaPedidos(Long localId, LocalDateTime inicio, LocalDateTime fin) {
		String sql = isH2() ? SQL_MAPA_PEDIDOS_H2 : SQL_MAPA_PEDIDOS_POSTGRES;
		return em.createNativeQuery(sql)
				.setParameter("localId", localId)
				.setParameter("inicio", inicio)
				.setParameter("fin", fin)
				.getResultList();
	}

	@SuppressWarnings("unchecked")
	public List<Object[]> findVentasPorPlatoYDia(Long localId, LocalDateTime inicio, LocalDateTime fin) {
		return em.createNativeQuery(SQL_VENTAS_POR_PLATO_DIA)
				.setParameter("localId", localId)
				.setParameter("inicio", inicio)
				.setParameter("fin", fin)
				.getResultList();
	}

	public List<Plato> findPlatosConPromociones(Long localId) {
		return em.createQuery(
						"SELECT DISTINCT p FROM Plato p LEFT JOIN FETCH p.promociones WHERE p.local.id = :localId",
						Plato.class)
				.setParameter("localId", localId)
				.getResultList();
	}

	@SuppressWarnings("unchecked")
	public List<Object[]> findFacturacionPorPlato(Long localId, LocalDateTime inicio, LocalDateTime fin) {
		return em.createNativeQuery(SQL_FACTURACION_POR_PLATO)
				.setParameter("localId", localId)
				.setParameter("inicio", inicio)
				.setParameter("fin", fin)
				.getResultList();
	}

	public double findTotalFacturadoPedidos(Long localId, LocalDateTime inicio, LocalDateTime fin) {
		Object result = em.createNativeQuery(SQL_TOTAL_FACTURADO_PEDIDOS)
				.setParameter("localId", localId)
				.setParameter("inicio", inicio)
				.setParameter("fin", fin)
				.getSingleResult();
		return ((Number) result).doubleValue();
	}

	@SuppressWarnings("unchecked")
	public List<Object[]> findDensidadDistancia(Long localId, LocalDateTime inicio, LocalDateTime fin) {
		return em.createNativeQuery(SQL_DENSIDAD_DISTANCIA)
				.setParameter("localId", localId)
				.setParameter("inicio", inicio)
				.setParameter("fin", fin)
				.getResultList();
	}

	public long contarPedidosNoCancelados(Long localId, LocalDateTime inicio, LocalDateTime fin) {
		Object result = em.createNativeQuery(SQL_COUNT_NO_CANCELADOS)
				.setParameter("localId", localId)
				.setParameter("inicio", inicio)
				.setParameter("fin", fin)
				.getSingleResult();
		return ((Number) result).longValue();
	}

	public long contarPedidosPorEstado(Long localId, String estado, LocalDateTime inicio, LocalDateTime fin) {
		Object result = em.createNativeQuery(SQL_COUNT_POR_ESTADO)
				.setParameter("localId", localId)
				.setParameter("estado", estado)
				.setParameter("inicio", inicio)
				.setParameter("fin", fin)
				.getSingleResult();
		return ((Number) result).longValue();
	}

	public long contarReclamos(Long localId, LocalDateTime inicio, LocalDateTime fin) {
		Object result = em.createNativeQuery(SQL_COUNT_RECLAMOS)
				.setParameter("localId", localId)
				.setParameter("inicio", inicio)
				.setParameter("fin", fin)
				.getSingleResult();
		return ((Number) result).longValue();
	}

	private boolean isH2() {
		return datasourceUrl != null && datasourceUrl.contains(":h2:");
	}
}
