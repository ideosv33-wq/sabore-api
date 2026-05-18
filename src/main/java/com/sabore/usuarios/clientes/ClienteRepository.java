/*
 * Repositorio Spring Data para la entidad Cliente.
 */
package com.sabore.usuarios.clientes;

import com.sabore.usuarios.enums.EstadoUsuario;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

	Optional<Cliente> findByEmail(String email);

	boolean existsByCi(Long ci);

	List<Cliente> findAllByEstado(EstadoUsuario estado);
}
