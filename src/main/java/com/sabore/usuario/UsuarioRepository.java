/*
 * Repositorio Spring Data del módulo usuarios (entidad base).
 * Acceso por id y por email.
 */
package com.sabore.usuario;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	Optional<Usuario> findByEmail(String email);

	boolean existsByEmail(String email);

	@Query("SELECT u.fotoPath FROM Usuario u WHERE u.id = :id")
	String findFotoPathById(@Param("id") Long id);

}
