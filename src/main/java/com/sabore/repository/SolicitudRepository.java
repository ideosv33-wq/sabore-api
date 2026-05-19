/*
 * Repositorio JPA de solicitudes de alta de locales.
 */
package com.sabore.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sabore.model.Solicitud;
import com.sabore.model.enums.EstadoSolicitud;

public interface SolicitudRepository extends JpaRepository<Solicitud, Long> {

	Optional<Solicitud> findByLocalId(Long localId);

	@Query("SELECT s FROM Solicitud s JOIN FETCH s.local l LEFT JOIN FETCH s.imagenes WHERE l.email = :email")
	Optional<Solicitud> findByLocalEmailWithLocalAndImagenes(@Param("email") String email);

	@Query("SELECT s FROM Solicitud s JOIN FETCH s.local l LEFT JOIN FETCH s.imagenes WHERE s.estado = :estado")
	List<Solicitud> findAllByEstadoWithLocalAndImagenes(@Param("estado") EstadoSolicitud estado);

	@Query("SELECT s FROM Solicitud s JOIN FETCH s.local l LEFT JOIN FETCH s.imagenes WHERE s.id = :id")
	Optional<Solicitud> findByIdWithLocalAndImagenes(@Param("id") Long id);
}
