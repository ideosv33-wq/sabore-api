/*
 * Repositorio JPA de categorías globales del catálogo.
 */
package com.sabore.categoria;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

	List<Categoria> findAllByOrderByNombreAsc();

	List<Categoria> findAllByActivaTrueOrderByNombreAsc();

	boolean existsByNombreIgnoreCase(String nombre);

	boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

	long countByIdIn(Collection<Long> ids);

	long countByIdInAndActivaTrue(Collection<Long> ids);

	@Query("SELECT p.local.id, cat.nombre FROM Plato p JOIN p.categorias cat WHERE p.local.id IN :ids GROUP BY p.local.id, cat.nombre")
	List<Object[]> findCategoriasGroupedByLocalIds(@Param("ids") List<Long> ids);

	@Query("SELECT cat.nombre FROM Plato p JOIN p.categorias cat WHERE p.local.id = :id GROUP BY p.local.id, cat.nombre")
	List<String> findCategoriasGroupedByLocalId(@Param("id") Long id);


}
