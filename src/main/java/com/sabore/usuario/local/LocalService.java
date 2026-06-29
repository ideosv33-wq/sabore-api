/*
 * Servicio de aplicación del local autenticado: perfil y disponibilidad operativa (CU-L3).
 */
package com.sabore.usuario.local;

import com.sabore.enums.*;
import com.sabore.exception.LocalNotFoundException;
import com.sabore.exception.NoSeEncontraronLocalesException;
import com.sabore.categoria.CategoriaRepository;
import com.sabore.usuario.*;
import com.sabore.usuario.cliente.Cliente;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.UsuarioNotFoundException;

import org.springframework.data.domain.Pageable;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class LocalService {

	private final LocalRepository localRepository;
	private final RoutingAPIsService routingAPIsService;
	private final UsuarioRepository usuarioRepository;
	private final CategoriaRepository categoriaRepository;
	@Value("${app.base-url}")
	private String baseUrl;

	public LocalService(LocalRepository localRepository,
						RoutingAPIsService routingAPIsService,
						UsuarioRepository usuarioRepository,
						CategoriaRepository categoriaRepository) {
		this.localRepository = localRepository;
		this.routingAPIsService = routingAPIsService;
		this.usuarioRepository = usuarioRepository;
		this.categoriaRepository = categoriaRepository;
	}

	@Transactional(readOnly = true)
	public LocalResponse getLocalProfileForOwner(String principalEmail) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		return LocalResponse.from(local);
	}

	@Transactional
	public LocalResponse activateAvailabilityForOwner(String principalEmail) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);
		if (applyActivateAvailability(local)) {
			local = localRepository.save(local);
		}
		return LocalResponse.from(local);
	}

	@Transactional
	public LocalResponse deactivateAvailabilityForOwner(String principalEmail) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);
		if (applyDeactivateAvailability(local)) {
			local = localRepository.save(local);
		}
		return LocalResponse.from(local);
	}

	private Local getLocalByEmailOrDeny(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		Local local = localRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Local no encontrado: " + email));
		if (local.getRol() != Rol.LOCAL) {
			throw new AccessDeniedException("Solo un local puede acceder a este recurso");
		}
		return local;
	}

	public Page<SimpleLocalDTO> getLocalesForCliente(String email, FilterSimpleLocalDTO filtro, Pageable pageable){

        Cliente cliente = getClienteConCoordenadas(email);

		Double countAvgValoraciones = null;
		Double avgPromedios = null;

		if (filtro.getOrdenamiento() == LocalOrdenamiento.RECOMENDADOS) {
			countAvgValoraciones = localRepository.countAvgValoraciones();              // Promedio de valoraciones x local.
			countAvgValoraciones = Math.max(countAvgValoraciones != null ? countAvgValoraciones : 1.0, 25.0);  // Si no hay valoraciones se pone valor predeterminado.

			avgPromedios = localRepository.avgDePromedios();			  // Promedio de valoroacion promedio de locales en sistema.
			avgPromedios = avgPromedios != null ? avgPromedios : 3.0;         // Si no hay valoraciones se pone valor predeterminado.
		}

			Page<SimpleLocalDTO> locales = localRepository.getLocalesFiltro(filtro, cliente.getDireccion().getLon(),
				cliente.getDireccion().getLat(), countAvgValoraciones, avgPromedios, pageable);

		if(locales.isEmpty()){
			throw new NoSeEncontraronLocalesException("No se encontraron locales");
		}

		//obtener categorias de local
		List<Long> idsLocales = locales.getContent().stream()
				.map(SimpleLocalDTO::getId)
				.toList();

		Map<Long, List<String>> categoriasPorLocal = categoriaRepository
				.findCategoriasGroupedByLocalIds(idsLocales)
				.stream()
				.collect(Collectors.groupingBy(
						row -> (Long) row[0],
						Collectors.mapping(row -> (String) row[1], Collectors.toList())
				));

		locales.getContent().forEach(local -> {
				local.setCategorias(categoriasPorLocal.getOrDefault(local.getId(), Collections.emptyList()));
				local.setFotoPath(baseUrl + "/locales/" + local.getId() + "/foto");
			}
		);

		return locales;
	}

	// este metodo lo uso en el plato. no usarlo para locales. puede causar bugs
	public List<Long> getAllLocalIdsForCliente(String email, FilterSimpleLocalDTO filtro) {
		Cliente cliente = getClienteConCoordenadas(email);

		Double countAvgValoraciones = null;
		Double avgPromedios = null;

		if (filtro.getOrdenamiento() == LocalOrdenamiento.RECOMENDADOS) {
			countAvgValoraciones = localRepository.countAvgValoraciones();
			countAvgValoraciones = countAvgValoraciones != null ? countAvgValoraciones : 25.0;

			avgPromedios = localRepository.avgDePromedios();
			avgPromedios = avgPromedios != null ? avgPromedios : 3.0;
		}

		// Huge page to effectively disable pagination
		Pageable hugePage = PageRequest.of(0, 1_000_000, Sort.unsorted());

		Page<SimpleLocalDTO> page = localRepository.getLocalesFiltro(
				filtro,
				cliente.getDireccion().getLon(),
				cliente.getDireccion().getLat(),
				countAvgValoraciones,
				avgPromedios,
				hugePage
		);

		return page.getContent().stream()
				.map(SimpleLocalDTO::getId)
				.toList();
	}

	public SimpleLocalDTO getLocalForCliente(String email, Long idLocal){

        Cliente cliente = getClienteConCoordenadas(email);

		Object[] wrapper = localRepository.getLocalId(idLocal, EstadoLocal.HABILITADO, TipoCalificacion.CLIENTE_A_LOCAL)
				.orElseThrow(() -> new LocalNotFoundException("Local no encontrado"));

        if (wrapper.length == 0) {
            throw new LocalNotFoundException("Local no encontrado");
        }

        Object[] row = (Object[]) wrapper[0];

		SimpleLocalDTO local =  new SimpleLocalDTO(
				(Long)    row[0],                                              // id
				(String)  row[1],                                             // nombre
				(Departamento) row[2],                                        // departamento
				(String)  row[3],                                             // localidad
				(String)  row[4],                                             // calle
				(Integer) row[5],                                             // numero
				(Integer) row[6],                                             // apto
				(Double) row[7],											  // lat
				(Double) row[8],											  // lon
				(DisponibilidadLocal) row[9],                                 // disponible
				(Float)   row[10],                                             // precioKM
				(Integer) row[11],                                             // rangoKM
				row[12] != null ? ((Number) row[12]).doubleValue() : null,  // comision                                          // comision
				(String)  row[13],                                            // fotoPath
				row[14] != null ? ((Number) row[14]).doubleValue() : 0.0,    // calificacion
				row[15] != null ? ((Number) row[15]).longValue()   : 0L      // cantCalificaciones
		);

		local.setCategorias(categoriaRepository.findCategoriasGroupedByLocalId(local.getId()));
		local.setDistanciaKM(routingAPIsService.distanciaLinealKm(cliente.getDireccion(), local.getDireccion()));
		local.calcularCostoEnvio();
		local.calcularEstaDentroAlcance();
		local.setFotoPath(baseUrl + "/locales/" + local.getId() + "/foto");
        local.setMetodosDePago(localRepository.findMetodosDePagoById(local.getId()));

		return local;
	}


    // Valida y obtiene cliente que tenga coordenas
    private Cliente getClienteConCoordenadas(String email) {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Cliente no encontrado"));
        if (!(usuario instanceof Cliente cliente)) {
            throw new AccessDeniedException("Solo un cliente puede acceder");
        }
        if (cliente.getDireccion() == null ||
                cliente.getDireccion().getLat() == null ||
                cliente.getDireccion().getLon() == null) {
            throw new RuntimeException("El cliente no tiene coordenadas");
        }
        return cliente;
    }

	private void assertLocalOperativo(Local local) {
		if (local.getEstaHabilitado() == EstadoLocal.BLOQUEADO) {
			throw new LocalNoHabilitadoException(
					"El local no está habilitado para realizar esta operación");
		}
	}

	/**
	 * Activa la disponibilidad operativa. Idempotente: si ya está {@link DisponibilidadLocal#DISPONIBLE},
	 * no modifica la entidad.
	 *
	 * @return {@code true} si el estado cambió y conviene persistir
	 */
	private boolean applyActivateAvailability(Local local) {
		if (local.getEstaDisponible() == DisponibilidadLocal.DISPONIBLE) {
			return false;
		}
		local.setEstaDisponible(DisponibilidadLocal.DISPONIBLE);
		return true;
	}

	/**
	 * Cierra la disponibilidad operativa. Idempotente: si ya está {@link DisponibilidadLocal#NO_DISPONIBLE},
	 * no modifica la entidad.
	 *
	 * @return {@code true} si el estado cambió y conviene persistir
	 */
	private boolean applyDeactivateAvailability(Local local) {
		if (local.getEstaDisponible() == DisponibilidadLocal.NO_DISPONIBLE) {
			return false;
		}
		local.setEstaDisponible(DisponibilidadLocal.NO_DISPONIBLE);
		return true;
	}
}
