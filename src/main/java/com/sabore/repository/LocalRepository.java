/*
 * Repositorio JPA del subtipo Local.
 */
package com.sabore.repository;

import java.util.List;
import java.util.Optional;

import com.sabore.dto.local.FilterSimpleLocalDTO;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.sabore.model.Local;
import org.springframework.data.jpa.repository.Query;
import com.sabore.dto.local.LocalResponse;
import org.springframework.data.repository.query.Param;
import com.sabore.dto.local.SimpleLocalDTO;

public interface LocalRepository extends JpaRepository<Local, Long>, LocalRepositoryCustom {

	Optional<Local> findByEmail(String email);

	boolean existsByRut(String rut);

	@Override
	Page<SimpleLocalDTO> getLocalesFiltro(FilterSimpleLocalDTO filtro, Double lon, Double lat, Double umbral, Double avgPromedios, Pageable pageable);

	@Query("SELECT AVG(SIZE(l.calificaciones)) FROM Local l")
	Double countAvgValoraciones();

	// ------ USA QUERY NATIVE PORQUE HQL NO ACEPTA SUBCONSULTAS EN EL FROM (FUE ALUMNO DE CROVETTO) -------
	@Query(value = "SELECT AVG(avg_local) FROM (SELECT AVG(valor) as avg_local FROM calificaciones GROUP BY local_id)", nativeQuery = true)
	Double avgDePromedios();
}