/*
 * Repositorio Spring Data para la entidad Cliente.
 */
package com.sabore.usuario.cliente;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ClienteRepository extends JpaRepository<Cliente, Long>, JpaSpecificationExecutor<Cliente> {

	Optional<Cliente> findByEmail(String email);

	boolean existsByCi(Long ci);

	boolean existsByCiAndIdNot(Long ci, Long id);
}
