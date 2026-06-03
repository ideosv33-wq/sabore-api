/*
 * Servicio de aplicación del local autenticado: perfil y disponibilidad operativa (CU-L3).
 */
package com.sabore.service;

import com.sabore.exception.NoSeEncontraronLocalesException;
import com.sabore.model.Cliente;
import com.sabore.model.Usuario;
import com.sabore.model.enums.LocalOrdenamiento;
import com.sabore.repository.CategoriaRepository;
import com.sabore.repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.dto.local.LocalResponse;
import com.sabore.dto.local.*;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.model.Local;
import com.sabore.model.enums.DisponibilidadLocal;
import com.sabore.model.enums.EstadoLocal;
import com.sabore.model.enums.Rol;
import com.sabore.repository.LocalRepository;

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

		Usuario usuario = usuarioRepository.findByEmail(email)
				.orElseThrow(() -> new RuntimeException("Cliente no encontrado"));

		if (!(usuario instanceof Cliente cliente)) {
			throw new AccessDeniedException("Solo un cliente puede acceder a este recurso");
		}
		if (cliente.getDireccion() == null ||
				cliente.getDireccion().getLat() == null ||
				cliente.getDireccion().getLon() == null) {
			throw new RuntimeException("El cliente no tiene una dirección registrada");
		}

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

		locales.getContent().forEach(local ->
				local.setCategorias(categoriasPorLocal.getOrDefault(local.getId(), Collections.emptyList()))
		);

		return locales;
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
