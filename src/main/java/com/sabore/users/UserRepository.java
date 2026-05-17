/*
 * Repositorio Spring Data del módulo usuarios.
 * Acceso a la base de datos por id y por nombre de usuario.
 */
package com.sabore.users;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByUsername(String username);

	boolean existsByUsername(String username);
}
