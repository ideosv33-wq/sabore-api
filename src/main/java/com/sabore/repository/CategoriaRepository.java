/*
 * Repositorio JPA de categorías globales del catálogo.
 */
package com.sabore.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sabore.model.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

	List<Categoria> findAllByOrderByNombreAsc();

	boolean existsByNombreIgnoreCase(String nombre);

	long countByIdIn(Collection<Long> ids);
}
