/*
 * Repositorio Spring Data del módulo usuarios (entidad base).
 * Acceso por id y por email.
 */
package com.sabore.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sabore.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	Optional<Usuario> findByEmail(String email);

	boolean existsByEmail(String email);
}
