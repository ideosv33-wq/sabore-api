package com.sabore.pedido;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import com.sabore.config.JacksonConfig;
import com.sabore.enums.ClienteDelLocalOrdenamiento;
import com.sabore.enums.Departamento;
import com.sabore.enums.EstadoPedido;
import com.sabore.usuario.local.ClienteDelLocalResponse;
import com.sabore.usuario.local.Local;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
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

	private static final String SQL_CLIENTES_POR_NOMBRE_H2 =
			"SELECT id FROM clientes WHERE LOWER(nombre || ' ' || apellido) LIKE LOWER('%' || :nombre || '%')";

	private static final String SQL_CLIENTES_POR_NOMBRE_POSTGRES =
			"SELECT id FROM clientes WHERE (nombre || ' ' || apellido) ILIKE '%' || :nombre || '%'";

	@PersistenceContext
	private EntityManager em;

	@Value("${spring.datasource.url:}")
	private String datasourceUrl;

	// =========================================================================
	// 1. FLUJO CLIENTE (Devuelve Entidad Pedido)
	// =========================================================================

	@Override
	public Page<Pedido> findByClienteWithFilters(
			Long clienteId,
			EstadoPedido estadoPedido,
			Instant fechaDesde,
			String nombreLocal,
			Pageable pageable) {
		List<Long> localIds = resolveLocalIdsPorNombre(nombreLocal);

		// Si buscó un nombre y no encontró nada, devolvemos página vacía directo sin ir a la base
		if (StringUtils.hasText(nombreLocal) && localIds.isEmpty()) {
			return new PageImpl<>(new ArrayList<>(), pageable, 0);
		}

		CriteriaBuilder cb = em.getCriteriaBuilder();
		CriteriaQuery<Pedido> cq = cb.createQuery(Pedido.class);
		Root<Pedido> root = cq.from(Pedido.class);

		// Usamos LEFT JOIN para evitar que restrinja filas si no hay filtro de texto activo
		Join<Pedido, Local> localJoin = root.join("local", JoinType.LEFT);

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
			Instant fechaDesde,
			List<Long> localIds) {
		CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
		Root<Pedido> root = countQuery.from(Pedido.class);
		Join<Pedido, Local> localJoin = root.join("local", JoinType.LEFT);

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
			Instant fechaDesde,
			List<Long> localIds) {
		List<Predicate> predicates = new ArrayList<>();

		predicates.add(cb.equal(root.get("cliente").get("id"), clienteId));

		if (estadoPedido != null) {
			predicates.add(cb.equal(root.get("estadoPedido"), estadoPedido));
		}
		if (fechaDesde != null) {
			predicates.add(cb.greaterThanOrEqualTo(root.get("fecha"), fechaDesde));
		}
		if (localIds != null && !localIds.isEmpty()) {
			predicates.add(localJoin.get("id").in(localIds));
		}
		return predicates.toArray(Predicate[]::new);
	}

	// =========================================================================
	// 2. FLUJO LOCAL (Corregido para devolver Entidad Pedido)
	// =========================================================================
// =========================================================================
	// FLUJO LOCAL
	// =========================================================================

	@Override
	public Page<Pedido> findByLocalWithFilters(
			Long localId,
			EstadoPedido estadoPedido,
			Instant fechaDesde,
			String nombreCliente,
			Pageable pageable) {

		List<Long> clienteIds = resolveClienteIdsPorNombre(nombreCliente);

		// Si se filtró por nombre de cliente pero no hubo coincidencias, evitamos la consulta
		if (StringUtils.hasText(nombreCliente) && (clienteIds == null || clienteIds.isEmpty())) {
			return new PageImpl<>(new ArrayList<>(), pageable, 0);
		}

		CriteriaBuilder cb = em.getCriteriaBuilder();
		CriteriaQuery<Pedido> cq = cb.createQuery(Pedido.class);
		Root<Pedido> root = cq.from(Pedido.class);

		// El Join solo se acopla si existen IDs de clientes para filtrar
		Join<Pedido, ?> clienteJoin = null;
		if (clienteIds != null && !clienteIds.isEmpty()) {
			clienteJoin = root.join("cliente", JoinType.INNER);
		}

		Predicate[] predicates =
				createLocalPredicates(cb, root, clienteJoin, localId, estadoPedido, fechaDesde, clienteIds);

		cq.select(root).where(predicates).orderBy(cb.desc(root.get("fecha")));

		TypedQuery<Pedido> query = em.createQuery(cq);
		query.setFirstResult((int) pageable.getOffset());
		query.setMaxResults(pageable.getPageSize());

		List<Pedido> pedidos = query.getResultList();
		long total = countTotalForLocal(cb, localId, estadoPedido, fechaDesde, clienteIds);

		return new PageImpl<>(pedidos, pageable, total);
	}

	private long countTotalForLocal(
			CriteriaBuilder cb,
			Long localId,
			EstadoPedido estadoPedido,
			Instant fechaDesde,
			List<Long> clienteIds) {

		CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
		Root<Pedido> root = countQuery.from(Pedido.class);

		Join<Pedido, ?> clienteJoin = null;
		if (clienteIds != null && !clienteIds.isEmpty()) {
			clienteJoin = root.join("cliente", JoinType.INNER);
		}

		Predicate[] predicates =
				createLocalPredicates(cb, root, clienteJoin, localId, estadoPedido, fechaDesde, clienteIds);

		countQuery.select(cb.count(root)).where(predicates);
		return em.createQuery(countQuery).getSingleResult();
	}

	private static Predicate[] createLocalPredicates(
			CriteriaBuilder cb,
			Root<Pedido> root,
			Join<Pedido, ?> clienteJoin,
			Long localId,
			EstadoPedido estadoPedido,
			Instant fechaDesde,
			List<Long> clienteIds) {

		List<Predicate> predicates = new ArrayList<>();

		// Filtro base requerido
		predicates.add(cb.equal(root.get("local").get("id"), localId));

		if (estadoPedido != null) {
			predicates.add(cb.equal(root.get("estadoPedido"), estadoPedido));
		}

		if (fechaDesde != null) {
			// Rango adaptado para capturar el día completo (en zona Montevideo) sin conflictos de hora/ms
			Instant inicioDiaLimite = fechaDesde.atZone(JacksonConfig.ZONA_APP).toLocalDate()
					.atStartOfDay(JacksonConfig.ZONA_APP).toInstant();
			Instant finDiaHoy = LocalDate.now(JacksonConfig.ZONA_APP).atTime(LocalTime.MAX)
					.atZone(JacksonConfig.ZONA_APP).toInstant();
			predicates.add(cb.between(root.get("fecha"), inicioDiaLimite, finDiaHoy));
		}

		if (clienteJoin != null && clienteIds != null && !clienteIds.isEmpty()) {
			predicates.add(clienteJoin.get("id").in(clienteIds));
		}

		return predicates.toArray(Predicate[]::new);
	}
	// =========================================================================
	// 3. CLIENTES DEL LOCAL (agregación de pedidos ENTREGADO por cliente)
	// =========================================================================

	private static final String SQL_CLIENTES_DEL_LOCAL = """
			SELECT c.id, c.nombre, c.departamento, COUNT(*) AS cantidad
			FROM pedidos p
			JOIN clientes c ON c.id = p.cliente_id
			WHERE p.local_id = :localId
			  AND p.estado_pedido = 'ENTREGADO'
			  AND (:departamento = '' OR c.departamento = :departamento)
			GROUP BY c.id, c.nombre, c.departamento
			HAVING COUNT(*) > :min AND COUNT(*) <= :max
			ORDER BY """;

	private static final String SQL_CLIENTES_DEL_LOCAL_COUNT = """
			SELECT COUNT(*) FROM (
			  SELECT c.id
			  FROM pedidos p
			  JOIN clientes c ON c.id = p.cliente_id
			  WHERE p.local_id = :localId
			    AND p.estado_pedido = 'ENTREGADO'
			    AND (:departamento = '' OR c.departamento = :departamento)
			  GROUP BY c.id
			  HAVING COUNT(*) > :min AND COUNT(*) <= :max
			) t
			""";

	@Override
	@SuppressWarnings("unchecked")
	public Page<ClienteDelLocalResponse> findClientesDelLocal(
			Long localId,
			String departamento,
			long min,
			long max,
			ClienteDelLocalOrdenamiento orden,
			Pageable pageable) {

		String orderBy = switch (orden != null ? orden : ClienteDelLocalOrdenamiento.NOMBRE_ASC) {
			case NOMBRE_ASC -> "c.nombre ASC";
			case NOMBRE_DESC -> "c.nombre DESC";
			case CANTIDAD_ASC -> "cantidad ASC, c.nombre ASC";
			case CANTIDAD_DESC -> "cantidad DESC, c.nombre ASC";
		};

		Query query = em.createNativeQuery(SQL_CLIENTES_DEL_LOCAL + " " + orderBy)
				.setParameter("localId", localId)
				.setParameter("departamento", departamento)
				.setParameter("min", min)
				.setParameter("max", max);
		query.setFirstResult((int) pageable.getOffset());
		query.setMaxResults(pageable.getPageSize());

		List<Object[]> rows = query.getResultList();
		List<ClienteDelLocalResponse> clientes = new ArrayList<>(rows.size());
		for (Object[] row : rows) {
			clientes.add(new ClienteDelLocalResponse(
					((Number) row[0]).longValue(),
					(String) row[1],
					Departamento.valueOf((String) row[2]),
					((Number) row[3]).longValue()));
		}

		long total = ((Number) em.createNativeQuery(SQL_CLIENTES_DEL_LOCAL_COUNT)
				.setParameter("localId", localId)
				.setParameter("departamento", departamento)
				.setParameter("min", min)
				.setParameter("max", max)
				.getSingleResult()).longValue();

		return new PageImpl<>(clientes, pageable, total);
	}

	// =========================================================================
	// 4. RESOLUTORES NATIVOS Y UTILS
	// =========================================================================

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

	@SuppressWarnings("unchecked")
	private List<Long> resolveClienteIdsPorNombre(String nombreCliente) {
		if (!StringUtils.hasText(nombreCliente)) {
			return null;
		}
		String sql = usesH2() ? SQL_CLIENTES_POR_NOMBRE_H2 : SQL_CLIENTES_POR_NOMBRE_POSTGRES;
		return em.createNativeQuery(sql)
				.setParameter("nombre", nombreCliente.trim())
				.getResultList()
				.stream()
				.map(id -> ((Number) id).longValue())
				.toList();
	}

	private boolean usesH2() {
		return datasourceUrl != null && datasourceUrl.contains(":h2:");
	}
}