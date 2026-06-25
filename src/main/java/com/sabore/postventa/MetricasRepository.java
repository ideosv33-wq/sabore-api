/*
 * Repositorio de consultas agregadas para métricas del local (mapa de calor de pedidos).
 */
package com.sabore.postventa;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
public class MetricasRepository {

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
			  AND p.fecha >= :inicioMes
			  AND p.fecha < :finMes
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
			  AND p.fecha >= :inicioMes
			  AND p.fecha < :finMes
			  AND c.lat IS NOT NULL
			  AND c.lon IS NOT NULL
			GROUP BY
			    TRUNCATE(CAST(c.lat AS DECIMAL(10, 6)), 3),
			    TRUNCATE(CAST(c.lon AS DECIMAL(10, 6)), 3)
			""";

	@PersistenceContext
	private EntityManager em;

	@Value("${spring.datasource.url:}")
	private String datasourceUrl;

	@SuppressWarnings("unchecked")
	public List<Object[]> findMapaPedidos(Long localId, LocalDateTime inicioMes, LocalDateTime finMes) {
		String sql = isH2() ? SQL_MAPA_PEDIDOS_H2 : SQL_MAPA_PEDIDOS_POSTGRES;
		return em.createNativeQuery(sql)
				.setParameter("localId", localId)
				.setParameter("inicioMes", inicioMes)
				.setParameter("finMes", finMes)
				.getResultList();
	}

	private boolean isH2() {
		return datasourceUrl != null && datasourceUrl.contains(":h2:");
	}
}
