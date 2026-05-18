/*
 * Repositorio Spring Data para la entidad Administrador.
 */
package com.sabore.usuarios.administradores;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AdministradorRepository extends JpaRepository<Administrador, Long> {

	Optional<Administrador> findByEmail(String email);

	boolean existsByEmail(String email);
}
