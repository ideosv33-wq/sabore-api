/*
 * Repositorio JPA de promociones creadas por un local.
 */
package com.sabore.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sabore.model.Promocion;

public interface PromocionRepository extends JpaRepository<Promocion, Long> {

	List<Promocion> findByLocalIdOrderByFechaInicioDesc(Long localId);

	Optional<Promocion> findByIdAndLocalId(Long id, Long localId);

	List<Promocion> findByIdInAndLocalId(Collection<Long> ids, Long localId);
}
