/*
 * Repositorio Spring Data para la entidad Administrador.
 */
package com.sabore.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sabore.model.Administrador;

public interface AdministradorRepository extends JpaRepository<Administrador, Long> {

	Optional<Administrador> findByEmail(String email);

	boolean existsByEmail(String email);
}
