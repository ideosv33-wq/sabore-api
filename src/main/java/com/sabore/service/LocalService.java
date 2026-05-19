/*
 * Servicio del subtipo Local: perfil /yo, avatar y comprobaciones de habilitación operativa.
 */
package com.sabore.service;

import java.util.HashSet;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.model.Local;
import com.sabore.model.Direccion;
import com.sabore.repository.LocalRepository;
import com.sabore.dto.cliente.DireccionRequest;
import com.sabore.model.enums.EstadoLocal;
import com.sabore.model.enums.Rol;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.dto.local.UpdateLocalRequest;
import com.sabore.service.AlmacenamientoAvatarUsuarioService;

@Service
public class LocalService {

	private final LocalRepository localRepository;
	private final PasswordEncoder passwordEncoder;
	private final AlmacenamientoAvatarUsuarioService almacenamientoAvatarUsuarioService;

	public LocalService(
			LocalRepository localRepository,
			PasswordEncoder passwordEncoder,
			AlmacenamientoAvatarUsuarioService almacenamientoAvatarUsuarioService) {
		this.localRepository = localRepository;
		this.passwordEncoder = passwordEncoder;
		this.almacenamientoAvatarUsuarioService = almacenamientoAvatarUsuarioService;
	}

	@Transactional(readOnly = true)
	public Local getLocalByEmail(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		return localRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Local no encontrado: " + email));
	}

	@Transactional(readOnly = true)
	public Local getLocalByEmailOrDeny(String principalEmail) {
		Local local = getLocalByEmail(principalEmail);
		if (local.getRol() != Rol.LOCAL) {
			throw new AccessDeniedException("Solo un local puede acceder a este recurso");
		}
		return local;
	}

	@Transactional
	public Local updateCurrentLocal(String principalEmail, UpdateLocalRequest request) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);
		if (request.password() != null && !request.password().isBlank()) {
			local.setPasswordHash(passwordEncoder.encode(request.password()));
		}
		if (request.nombre() != null && !request.nombre().isBlank()) {
			local.setNombre(request.nombre().trim());
		}
		if (request.direccion() != null) {
			applyDireccion(local, request.direccion());
		}
		if (request.nombreBanco() != null && !request.nombreBanco().isBlank()) {
			local.setNombreBanco(request.nombreBanco().trim());
		}
		if (request.cuentaBancaria() != null && !request.cuentaBancaria().isBlank()) {
			local.setCuentaBancaria(request.cuentaBancaria().trim());
		}
		if (request.metodosDePago() != null && !request.metodosDePago().isEmpty()) {
			local.setMetodosDePago(new HashSet<>(request.metodosDePago()));
		}
		if (request.rangoKM() != null) {
			local.setRangoKM(request.rangoKM());
		}
		if (request.precioKM() != null) {
			local.setPrecioKM(request.precioKM());
		}
		return localRepository.save(local);
	}

	@Transactional
	public Local updateCurrentLocalFoto(String principalEmail, MultipartFile foto) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);
		almacenamientoAvatarUsuarioService.deleteAvatarIfExists(local.getFotoPath());
		String relativePath = almacenamientoAvatarUsuarioService.storeAvatarLocal(local.getId(), foto);
		local.setFotoPath(relativePath);
		return localRepository.save(local);
	}

	@Transactional(readOnly = true)
	public String getCurrentLocalFotoPath(String principalEmail) {
		return getLocalByEmailOrDeny(principalEmail).getFotoPath();
	}

	public void assertLocalOperativo(Local local) {
		if (local.getEstaHabilitado() == EstadoLocal.BLOQUEADO) {
			throw new LocalNoHabilitadoException(
					"El local no está habilitado para realizar esta operación");
		}
	}

	private static void applyDireccion(Local local, DireccionRequest request) {
		Direccion direccion = local.getDireccion();
		if (request.departamento() != null) {
			direccion.setDepartamento(request.departamento());
		}
		if (request.localidad() != null && !request.localidad().isBlank()) {
			direccion.setLocalidad(request.localidad().trim());
		}
		if (request.calle() != null && !request.calle().isBlank()) {
			direccion.setCalle(request.calle().trim());
		}
		if (request.numero() != null) {
			direccion.setNumero(request.numero());
		}
		if (request.apto() != null) {
			direccion.setApto(request.apto());
		}
	}
}
