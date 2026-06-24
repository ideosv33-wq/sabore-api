/*
 * Repositorio JPA de calificaciones entre clientes y locales.
 */
package com.sabore.calificacion;

import com.sabore.enums.TipoCalificacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Set;

public interface CalificacionRepository extends JpaRepository<Calificacion, Integer> {

	@Query("SELECT count(c) > 0 FROM Calificacion c WHERE c.cliente.email = :email AND c.local.id = :idLocal AND c.tipo = :tipo")
	boolean existeCalificacionPorTipo(
			@Param("email") String email,
			@Param("idLocal") Long idLocal,
			@Param("tipo") TipoCalificacion tipo);

	Set<Calificacion> findByLocalIdAndTipo(Long localId, TipoCalificacion tipo);
}
