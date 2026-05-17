/*
 * Repositorio Spring Data del módulo usuarios.
 * Acceso a la base de datos por id y por nombre de usuario.
 */
package com.sabore.usuarios;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	Optional<Usuario> findByUsername(String username);

	boolean existsByUsername(String username);
}
