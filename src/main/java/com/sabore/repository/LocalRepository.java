/*
 * Repositorio JPA del subtipo Local.
 */
package com.sabore.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sabore.model.Local;

public interface LocalRepository extends JpaRepository<Local, Long> {

	Optional<Local> findByEmail(String email);

	boolean existsByRut(String rut);
}
