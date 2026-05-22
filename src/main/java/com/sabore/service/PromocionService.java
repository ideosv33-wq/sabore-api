/*
 * Servicio de aplicación de promociones del local autenticado (CRUD).
 */
package com.sabore.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.dto.promocion.NewPromocionDTO;
import com.sabore.dto.promocion.PromocionResponse;
import com.sabore.dto.promocion.UpdatePromocionDTO;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.PromocionFechasInvalidasException;
import com.sabore.exception.PromocionNotFoundException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.model.Local;
import com.sabore.model.Promocion;
import com.sabore.model.enums.EstadoLocal;
import com.sabore.model.enums.Rol;
import com.sabore.repository.LocalRepository;
import com.sabore.repository.PromocionRepository;

@Service
public class PromocionService {

	private final PromocionRepository promocionRepository;
	private final LocalRepository localRepository;

	public PromocionService(PromocionRepository promocionRepository, LocalRepository localRepository) {
		this.promocionRepository = promocionRepository;
		this.localRepository = localRepository;
	}

	@Transactional
	public PromocionResponse createPromocion(String principalEmail, NewPromocionDTO request) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);
		assertFechasValidas(request.fechaInicio(), request.fechaFin());

		Promocion promocion = new Promocion(
				local,
				request.fechaInicio(),
				request.fechaFin(),
				request.diaAplica(),
				request.porcentajeDescuento());
		promocion = promocionRepository.save(promocion);
		return PromocionResponse.from(promocion);
	}

	@Transactional(readOnly = true)
	public List<PromocionResponse> listPromocionesForOwner(String principalEmail) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		return promocionRepository.findByLocalIdOrderByFechaInicioDesc(local.getId()).stream()
				.map(PromocionResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public PromocionResponse getPromocionByIdForOwner(String principalEmail, Long idPromocion) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		Promocion promocion = promocionRepository
				.findByIdAndLocalId(idPromocion, local.getId())
				.orElseThrow(() -> new PromocionNotFoundException("Promoción no encontrada: " + idPromocion));
		return PromocionResponse.from(promocion);
	}

	@Transactional
	public PromocionResponse updatePromocionForOwner(
			String principalEmail, Long idPromocion, UpdatePromocionDTO request) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);

		Promocion promocion = promocionRepository
				.findByIdAndLocalId(idPromocion, local.getId())
				.orElseThrow(() -> new PromocionNotFoundException("Promoción no encontrada: " + idPromocion));

		if (request.getFechaInicio() != null) {
			promocion.setFechaInicio(request.getFechaInicio());
		}
		if (request.getFechaFin() != null) {
			promocion.setFechaFin(request.getFechaFin());
		}
		if (request.isDiaAplicaSpecified()) {
			promocion.setDiaAplica(request.getDiaAplica());
		}
		if (request.getPorcentajeDescuento() != null) {
			promocion.setPorcentajeDescuento(request.getPorcentajeDescuento());
		}
		assertFechasValidas(promocion.getFechaInicio(), promocion.getFechaFin());

		promocion = promocionRepository.save(promocion);
		return PromocionResponse.from(promocion);
	}

	@Transactional
	public void deletePromocionForOwner(String principalEmail, Long idPromocion) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);

		Promocion promocion = promocionRepository
				.findByIdAndLocalId(idPromocion, local.getId())
				.orElseThrow(() -> new PromocionNotFoundException("Promoción no encontrada: " + idPromocion));
		promocionRepository.delete(promocion);
	}

	private static void assertFechasValidas(LocalDate fechaInicio, LocalDate fechaFin) {
		if (fechaFin.isBefore(fechaInicio)) {
			throw new PromocionFechasInvalidasException(
					"La fecha de fin no puede ser anterior a la fecha de inicio");
		}
	}

	@Transactional(readOnly = true)
	public Local getLocalByEmailOrDeny(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		Local local = localRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Local no encontrado: " + email));
		if (local.getRol() != Rol.LOCAL) {
			throw new AccessDeniedException("Solo un local puede acceder a este recurso");
		}
		return local;
	}

	public void assertLocalOperativo(Local local) {
		if (local.getEstaHabilitado() == EstadoLocal.BLOQUEADO) {
			throw new LocalNoHabilitadoException(
					"El local no está habilitado para realizar esta operación");
		}
	}
}
