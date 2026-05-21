/*
 * Servicio de aplicación del menú de platos de un local (CU-L2 y CRUD asociado).
 */
package com.sabore.service;

import java.nio.file.Path;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.dto.plato.FilterPlatoDTO;
import com.sabore.dto.plato.NewPlatoDTO;
import com.sabore.dto.plato.PlatoResponse;
import com.sabore.dto.plato.UpdatePlatoDTO;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.PlatoNombreDuplicadoException;
import com.sabore.exception.PlatoNotFoundException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.model.Local;
import com.sabore.model.Plato;
import com.sabore.model.enums.EstadoLocal;
import com.sabore.model.enums.Rol;
import com.sabore.repository.LocalRepository;
import com.sabore.repository.PlatoRepository;

@Service
public class PlatoService {

	private final PlatoRepository platoRepository;
	private final LocalRepository localRepository;
	private final AlmacenamientoImagenPlatoService almacenamientoImagenPlatoService;

	public PlatoService(
			PlatoRepository platoRepository,
			LocalRepository localRepository,
			AlmacenamientoImagenPlatoService almacenamientoImagenPlatoService) {
		this.platoRepository = platoRepository;
		this.localRepository = localRepository;
		this.almacenamientoImagenPlatoService = almacenamientoImagenPlatoService;
	}

	/** Valida datos e imagen sin persistir (flujo alternativo del CU-L2 / POST validar). */
	@Transactional(readOnly = true)
	public void validateNewPlato(NewPlatoDTO request, MultipartFile imagen) {
		almacenamientoImagenPlatoService.validateOptionalImage(imagen);
	}

	@Transactional
	public PlatoResponse createPlato(String principalEmail, NewPlatoDTO request, MultipartFile imagen) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);
		validateNewPlato(request, imagen);

		String nombre = request.nombre().trim();
		assertNombreDisponible(local.getId(), nombre, null);

		Plato plato = new Plato(local, nombre, request.descripcion().trim(), request.precio());
		plato.setEstaDisponible(request.estaDisponible() == null || request.estaDisponible());
		plato = platoRepository.save(plato);

		if (imagen != null && !imagen.isEmpty()) {
			String ruta = almacenamientoImagenPlatoService.storeImagenPlato(local.getId(), plato.getId(), imagen);
			plato.setRutaImagen(ruta);
			plato = platoRepository.save(plato);
		}

		return PlatoResponse.from(plato);
	}

	@Transactional(readOnly = true)
	public PlatoResponse getPlatoByIdForOwner(String principalEmail, Long idPlato) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		Plato plato = platoRepository
				.findByIdAndLocalIdWithLocal(idPlato, local.getId())
				.orElseThrow(() -> new PlatoNotFoundException("Plato no encontrado: " + idPlato));
		return PlatoResponse.from(plato);
	}

	@Transactional(readOnly = true)
	public List<PlatoResponse> getPlatosByFilterForOwner(String principalEmail, FilterPlatoDTO filter) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		FilterPlatoDTO criteria = filter != null ? filter : new FilterPlatoDTO(null);
		List<Plato> platos;
		if (criteria.estaDisponible() != null) {
			platos = platoRepository.findByLocalIdAndEstaDisponibleOrderByNombreAsc(
					local.getId(), criteria.estaDisponible());
		}
		else {
			platos = platoRepository.findByLocalIdOrderByNombreAsc(local.getId());
		}
		return platos.stream().map(PlatoResponse::from).toList();
	}

	@Transactional
	public PlatoResponse updatePlatoForOwner(
			String principalEmail, Long idPlato, UpdatePlatoDTO request, MultipartFile imagen) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);
		almacenamientoImagenPlatoService.validateOptionalImage(imagen);

		Plato plato = platoRepository
				.findByIdAndLocalIdWithLocal(idPlato, local.getId())
				.orElseThrow(() -> new PlatoNotFoundException("Plato no encontrado: " + idPlato));

		if (request.nombre() != null && !request.nombre().isBlank()) {
			String nombre = request.nombre().trim();
			assertNombreDisponible(local.getId(), nombre, plato.getId());
			plato.setNombre(nombre);
		}
		if (request.descripcion() != null && !request.descripcion().isBlank()) {
			plato.setDescripcion(request.descripcion().trim());
		}
		if (request.precio() != null) {
			plato.setPrecio(request.precio());
		}
		if (request.estaDisponible() != null) {
			plato.setEstaDisponible(request.estaDisponible());
		}
		if (imagen != null && !imagen.isEmpty()) {
			almacenamientoImagenPlatoService.deleteImagenIfExists(plato.getRutaImagen());
			String ruta = almacenamientoImagenPlatoService.storeImagenPlato(local.getId(), plato.getId(), imagen);
			plato.setRutaImagen(ruta);
		}

		plato = platoRepository.save(plato);
		return PlatoResponse.from(plato);
	}

	@Transactional
	public void deletePlatoForOwner(String principalEmail, Long idPlato) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);

		Plato plato = platoRepository
				.findByIdAndLocalId(idPlato, local.getId())
				.orElseThrow(() -> new PlatoNotFoundException("Plato no encontrado: " + idPlato));

		almacenamientoImagenPlatoService.deleteImagenIfExists(plato.getRutaImagen());
		platoRepository.delete(plato);
	}

	@Transactional(readOnly = true)
	public PathHolder getPlatoImagenPathForOwner(String principalEmail, Long idPlato) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		Plato plato = platoRepository
				.findByIdAndLocalId(idPlato, local.getId())
				.orElseThrow(() -> new PlatoNotFoundException("Plato no encontrado: " + idPlato));
		if (plato.getRutaImagen() == null || plato.getRutaImagen().isBlank()) {
			throw new PlatoNotFoundException("El plato no tiene imagen");
		}
		return new PathHolder(
				almacenamientoImagenPlatoService.readImagenPlato(plato.getRutaImagen()),
				plato.getRutaImagen());
	}

	private void assertNombreDisponible(Long localId, String nombre, Long platoIdExcluido) {
		boolean duplicado = platoIdExcluido == null
				? platoRepository.existsByLocalIdAndNombreIgnoreCase(localId, nombre)
				: platoRepository.existsByLocalIdAndNombreIgnoreCaseAndIdNot(localId, nombre, platoIdExcluido);
		if (duplicado) {
			throw new PlatoNombreDuplicadoException("Ya existe un plato con ese nombre en el menú");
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

	public record PathHolder(Path path, String rutaRelativa) {
	}
}
