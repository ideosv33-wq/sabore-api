/*
 * Repositorio JPA del subtipo Local.
 */
package com.sabore.usuario.local;

import java.util.Optional;
import java.util.Set;

import com.sabore.enums.EstadoLocal;
import com.sabore.enums.MetodoPago;
import com.sabore.enums.TipoCalificacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LocalRepository extends JpaRepository<Local, Long>, JpaSpecificationExecutor<Local>, LocalRepositoryCustom {

	Optional<Local> findByEmail(String email);

	boolean existsByRut(String rut);

	@Override
	Page<SimpleLocalDTO> getLocalesFiltro(FilterSimpleLocalDTO filtro, Double lon, Double lat, Double umbral, Double avgPromedios, Pageable pageable);

	@Query("SELECT AVG(SIZE(l.calificaciones)) FROM Local l")
	Double countAvgValoraciones();

	// ------ USA QUERY NATIVE PORQUE HQL NO ACEPTA SUBCONSULTAS EN EL FROM (FUE ALUMNO DE CROVETTO) -------
	@Query(value = "SELECT AVG(avg_local) FROM (SELECT AVG(valor) as avg_local FROM calificaciones WHERE tipo = 'CLIENTE_A_LOCAL' GROUP BY local_id)", nativeQuery = true)
	Double avgDePromedios();


	@Query(value = "SELECT l.metodosDePago FROM Local l WHERE l.id = :id")
	Set<MetodoPago> findMetodosDePagoById(@Param("id") Long id);

	@Query("SELECT l.id, l.nombre, l.direccion.departamento, l.direccion.localidad, " +
			"l.direccion.calle, l.direccion.numero, l.direccion.apto, " +
			"l.direccion.lat, l.direccion.lon, " +
			"l.estaDisponible, l.precioKM, l.rangoKM, l.comision, l.fotoPath, " +
			"AVG(c.valor), COUNT(c.id) " +
			"FROM Local l LEFT JOIN l.calificaciones c ON c.tipo = com.sabore.enums.TipoCalificacion.CLIENTE_A_LOCAL " +
			"WHERE l.id = :idLocal AND l.estaHabilitado = :estado " +
			"AND (c.tipo IS NULL OR c.tipo = :tipoCalificacion)  " +
			"GROUP BY l.id, l.nombre, l.direccion.departamento, l.direccion.localidad, " +
			"l.direccion.calle, l.direccion.numero, l.direccion.apto, " +
			"l.estaDisponible, l.precioKM, l.rangoKM, l.comision, l.fotoPath")
	Optional<Object[]> getLocalId(
			@Param("idLocal") Long idLocal,
			@Param("estado") EstadoLocal estado,
			@Param("tipoCalificacion") TipoCalificacion tipoCalificacion);

}