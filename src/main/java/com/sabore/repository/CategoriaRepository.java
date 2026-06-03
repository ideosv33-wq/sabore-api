/*
 * Repositorio JPA de categorías globales del catálogo.
 */
package com.sabore.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sabore.model.Categoria;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

	List<Categoria> findAllByOrderByNombreAsc();

	boolean existsByNombreIgnoreCase(String nombre);

	long countByIdIn(Collection<Long> ids);

	@Query("SELECT p.local.id, cat.nombre FROM Plato p JOIN p.categorias cat WHERE p.local.id IN :ids GROUP BY p.local.id, cat.nombre")
	List<Object[]> findCategoriasGroupedByLocalIds(@Param("ids") List<Long> ids);
}
