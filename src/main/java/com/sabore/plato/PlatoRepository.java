/*
 * Repositorio JPA de platos del menú de un local.
 * Consultas acotadas por localId para el menú del local autenticado (CU-L2 y CRUD asociado).
 */
package com.sabore.plato;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlatoRepository extends JpaRepository<Plato, Long>, JpaSpecificationExecutor<Plato>, PlatoRepositoryCustom {

	@Query(
			"""
			SELECT DISTINCT p FROM Plato p
			LEFT JOIN FETCH p.categorias
			LEFT JOIN FETCH p.promociones
			WHERE p.local.id = :localId
			ORDER BY p.nombre ASC
			""")
	List<Plato> findByLocalIdOrderByNombreAsc(@Param("localId") Long localId);

	@Query(
			"""
			SELECT DISTINCT p FROM Plato p
			LEFT JOIN FETCH p.categorias
			LEFT JOIN FETCH p.promociones
			WHERE p.local.id = :localId AND p.estaDisponible = :estaDisponible
			ORDER BY p.nombre ASC
			""")
	List<Plato> findByLocalIdAndEstaDisponibleOrderByNombreAsc(
			@Param("localId") Long localId, @Param("estaDisponible") boolean estaDisponible);

	Optional<Plato> findByIdAndLocalId(Long id, Long localId);

	@Query(
			"""
			SELECT DISTINCT p FROM Plato p
			JOIN FETCH p.local
			LEFT JOIN FETCH p.categorias
			LEFT JOIN FETCH p.promociones
			WHERE p.id = :id AND p.local.id = :localId
			""")
	Optional<Plato> findByIdAndLocalIdWithLocal(@Param("id") Long id, @Param("localId") Long localId);

	@Query(
			"""
			SELECT DISTINCT p FROM Plato p
			JOIN FETCH p.local
			LEFT JOIN FETCH p.categorias
			LEFT JOIN FETCH p.promociones
			WHERE p.id = :id AND p.estaDisponible = true
			""")
	Optional<Plato> findByIdDisponibleWithLocal(@Param("id") Long id);

	boolean existsByLocalIdAndNombreIgnoreCase(Long localId, String nombre);

	boolean existsByLocalIdAndNombreIgnoreCaseAndIdNot(Long localId, String nombre, Long id);
}