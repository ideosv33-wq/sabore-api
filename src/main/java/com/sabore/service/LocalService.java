/*
 * Servicio de aplicación del local autenticado: perfil y disponibilidad operativa (CU-L3).
 */
package com.sabore.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.dto.local.LocalResponse;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.model.Local;
import com.sabore.model.enums.DisponibilidadLocal;
import com.sabore.model.enums.EstadoLocal;
import com.sabore.model.enums.Rol;
import com.sabore.repository.LocalRepository;

@Service
public class LocalService {

	private final LocalRepository localRepository;

	public LocalService(LocalRepository localRepository) {
		this.localRepository = localRepository;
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
