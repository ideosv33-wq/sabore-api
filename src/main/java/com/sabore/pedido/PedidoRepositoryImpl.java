/*
 * Implementación Criteria del historial de pedidos del cliente con filtros y paginación.
 */
package com.sabore.pedido;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import com.sabore.enums.EstadoPedido;
import com.sabore.usuario.local.Local;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

@Repository
public class PedidoRepositoryImpl implements PedidoRepositoryCustom {

	private static final String SQL_LOCALES_POR_NOMBRE_H2 =
			"SELECT id FROM locales WHERE nombre LIKE '%' || :nombre || '%'";

	private static final String SQL_LOCALES_POR_NOMBRE_POSTGRES =
			"SELECT id FROM locales WHERE nombre ILIKE '%' || :nombre || '%'";

	@PersistenceContext
	private EntityManager em;

	@Value("${spring.datasource.url:}")
	private String datasourceUrl;

	/** Ejecuta la consulta paginada y devuelve la página de entidades Pedido. */
	@Override
	public Page<Pedido> findByClienteWithFilters(
			Long clienteId,
			EstadoPedido estadoPedido,
			LocalDateTime fechaDesde,
			String nombreLocal,
			Pageable pageable) {
		List<Long> localIds = resolveLocalIdsPorNombre(nombreLocal);

		CriteriaBuilder cb = em.getCriteriaBuilder();
		CriteriaQuery<Pedido> cq = cb.createQuery(Pedido.class);
		Root<Pedido> root = cq.from(Pedido.class);
		Join<Pedido, Local> localJoin = root.join("local", JoinType.INNER);

		Predicate[] predicates =
				buildPredicates(cb, root, localJoin, clienteId, estadoPedido, fechaDesde, localIds);
		cq.select(root).where(predicates).orderBy(cb.desc(root.get("fecha")));

		TypedQuery<Pedido> query = em.createQuery(cq);
		query.setFirstResult((int) pageable.getOffset());
		query.setMaxResults(pageable.getPageSize());

		List<Pedido> pedidos = query.getResultList();
		long total = contarTotal(cb, clienteId, estadoPedido, fechaDesde, localIds);
		return new PageImpl<>(pedidos, pageable, total);
	}

	private long contarTotal(
			CriteriaBuilder cb,
			Long clienteId,
			EstadoPedido estadoPedido,
			LocalDateTime fechaDesde,
			List<Long> localIds) {
		CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
		Root<Pedido> root = countQuery.from(Pedido.class);
		Join<Pedido, Local> localJoin = root.join("local", JoinType.INNER);

		Predicate[] predicates =
				buildPredicates(cb, root, localJoin, clienteId, estadoPedido, fechaDesde, localIds);
		countQuery.select(cb.count(root)).where(predicates);
		return em.createQuery(countQuery).getSingleResult();
	}

	private static Predicate[] buildPredicates(
			CriteriaBuilder cb,
			Root<Pedido> root,
			Join<Pedido, Local> localJoin,
			Long clienteId,
			EstadoPedido estadoPedido,
			LocalDateTime fechaDesde,
			List<Long> localIds) {
		List<Predicate> predicates = new ArrayList<>();
		predicates.add(cb.equal(root.get("cliente").get("id"), clienteId));
		if (estadoPedido != null) {
			predicates.add(cb.equal(root.get("estadoPedido"), estadoPedido));
		}
		if (fechaDesde != null) {
			predicates.add(cb.greaterThanOrEqualTo(root.get("fecha"), fechaDesde));
		}
		if (localIds != null) {
			predicates.add(localJoin.get("id").in(localIds));
		}
		return predicates.toArray(Predicate[]::new);
	}

	/**
	 * Resuelve ids de locales cuyo nombre comercial contiene el término.
	 * Postgres: {@code ILIKE} (case-insensitive). H2 (tests): {@code LIKE} case-sensitive.
	 * {@code null} si no hay filtro por nombre; lista vacía si ningún local coincide.
	 */
	@SuppressWarnings("unchecked")
	private List<Long> resolveLocalIdsPorNombre(String nombreLocal) {
		if (!StringUtils.hasText(nombreLocal)) {
			return null;
		}
		String sql = usesH2() ? SQL_LOCALES_POR_NOMBRE_H2 : SQL_LOCALES_POR_NOMBRE_POSTGRES;
		return em.createNativeQuery(sql)
				.setParameter("nombre", nombreLocal.trim())
				.getResultList()
				.stream()
				.map(id -> ((Number) id).longValue())
				.toList();
	}

	private boolean usesH2() {
		return datasourceUrl != null && datasourceUrl.contains(":h2:");
	}
}
