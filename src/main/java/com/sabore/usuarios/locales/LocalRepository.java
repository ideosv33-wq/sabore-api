/*
 * Repositorio JPA del subtipo Local.
 */
package com.sabore.usuarios.locales;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LocalRepository extends JpaRepository<Local, Long> {

	Optional<Local> findByEmail(String email);

	boolean existsByRut(String rut);
}
