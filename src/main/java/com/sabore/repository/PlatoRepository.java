/*
 * Repositorio JPA de platos del menú de un local.
 * Consultas acotadas por localId para el menú del local autenticado (CU-L2 y CRUD asociado).
 */
package com.sabore.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sabore.model.Plato;

public interface PlatoRepository extends JpaRepository<Plato, Long> {

	List<Plato> findByLocalIdOrderByNombreAsc(Long localId);

	List<Plato> findByLocalIdAndEstaDisponibleOrderByNombreAsc(Long localId, boolean estaDisponible);

	Optional<Plato> findByIdAndLocalId(Long id, Long localId);

	@Query("SELECT p FROM Plato p JOIN FETCH p.local WHERE p.id = :id AND p.local.id = :localId")
	Optional<Plato> findByIdAndLocalIdWithLocal(@Param("id") Long id, @Param("localId") Long localId);

	boolean existsByLocalIdAndNombreIgnoreCase(Long localId, String nombre);

	boolean existsByLocalIdAndNombreIgnoreCaseAndIdNot(Long localId, String nombre, Long id);
}
