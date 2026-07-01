/*
 * Repositorio JPA de calificaciones entre clientes y locales.
 */
package com.sabore.calificacion;

import com.sabore.enums.TipoCalificacion;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;


public interface CalificacionRepository extends JpaRepository<Calificacion, Integer> {

	@Query("SELECT count(c) > 0 FROM Calificacion c WHERE c.cliente.email = :email AND c.local.id = :idLocal AND c.tipo = :tipo")
	boolean existeCalificacionClienteALocal(
			@Param("email") String email,
			@Param("idLocal") Long idLocal,
			@Param("tipo") TipoCalificacion tipo);

	@Query("SELECT count(c) > 0 FROM Calificacion c WHERE c.local.email = :email AND c.cliente.id = :idCliente AND c.tipo = :tipo")
	boolean existeCalificacionLocalACliente(
			@Param("email") String email,
			@Param("idCliente") Long idCliente,
			@Param("tipo") TipoCalificacion tipo);

	List<Calificacion> findByLocalIdAndTipo(Long localId, TipoCalificacion tipo, Pageable pageable);

	List<Calificacion> findByClienteIdAndTipo(Long clienteId, TipoCalificacion tipo, Pageable pageable);

	@Query("SELECT AVG(c.valor) FROM Calificacion c WHERE c.local.id = :idLocal AND c.tipo = :tipo")
	Double promedioCalificacionLocal(@Param("idLocal") Long idLocal, @Param("tipo") TipoCalificacion tipo);

	long countByLocalIdAndTipo(Long localId, TipoCalificacion tipo);

	@Query("SELECT AVG(c.valor) FROM Calificacion c WHERE c.cliente.id = :idCliente AND c.tipo = :tipo")
	Double promedioCalificacionCliente(@Param("idCliente") Long idCliente, @Param("tipo") TipoCalificacion tipo);

	long countByClienteIdAndTipo(Long clienteId, TipoCalificacion tipo);

	@Query("SELECT c.local.id, AVG(c.valor), COUNT(c.id) FROM Calificacion c "
			+ "WHERE c.local.id IN :ids AND c.tipo = :tipo GROUP BY c.local.id")
	List<Object[]> promediosLocalesPorIds(@Param("ids") Collection<Long> ids, @Param("tipo") TipoCalificacion tipo);

	@Query("SELECT c.cliente.id, AVG(c.valor), COUNT(c.id) FROM Calificacion c "
			+ "WHERE c.cliente.id IN :ids AND c.tipo = :tipo GROUP BY c.cliente.id")
	List<Object[]> promediosClientesPorIds(@Param("ids") Collection<Long> ids, @Param("tipo") TipoCalificacion tipo);

}


