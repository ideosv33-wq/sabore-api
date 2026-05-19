/*
 * Servicio del administrador: consulta del perfil y cambio de contraseña (sin registro público).
 */
package com.sabore.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.model.Administrador;
import com.sabore.repository.AdministradorRepository;
import com.sabore.repository.UsuarioRepository;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.service.AlmacenamientoAvatarUsuarioService;

@Service
public class AdministradorService {

	private final AdministradorRepository administradorRepository;
	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;
	private final AlmacenamientoAvatarUsuarioService almacenamientoAvatarUsuarioService;

	public AdministradorService(
			AdministradorRepository administradorRepository,
			UsuarioRepository usuarioRepository,
			PasswordEncoder passwordEncoder,
			AlmacenamientoAvatarUsuarioService almacenamientoAvatarUsuarioService) {
		this.administradorRepository = administradorRepository;
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
		this.almacenamientoAvatarUsuarioService = almacenamientoAvatarUsuarioService;
	}

	@Transactional(readOnly = true)
	public Administrador getAdministradorByEmail(String principalEmail) {
		return findAdministradorOrDeny(principalEmail);
	}

	@Transactional
	public Administrador updateCurrentAdministradorPassword(String principalEmail, String newRawPassword) {
		Administrador administrador = findAdministradorOrDeny(principalEmail);
		administrador.setPasswordHash(passwordEncoder.encode(newRawPassword));
		return administradorRepository.save(administrador);
	}

	@Transactional
	public Administrador updateCurrentAdministradorFoto(String principalEmail, MultipartFile foto) {
		Administrador administrador = findAdministradorOrDeny(principalEmail);
		almacenamientoAvatarUsuarioService.deleteAvatarIfExists(administrador.getFotoPath());
		String relativePath =
				almacenamientoAvatarUsuarioService.storeAvatarAdministrador(administrador.getId(), foto);
		administrador.setFotoPath(relativePath);
		return administradorRepository.save(administrador);
	}

	@Transactional(readOnly = true)
	public String getCurrentAdministradorFotoPath(String principalEmail) {
		return findAdministradorOrDeny(principalEmail).getFotoPath();
	}

	private Administrador findAdministradorOrDeny(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		return administradorRepository
				.findByEmail(email)
				.orElseThrow(() -> {
					if (usuarioRepository.existsByEmail(email)) {
						return new AccessDeniedException("Solo un administrador puede acceder a este recurso");
					}
					return new UsuarioNotFoundException("Administrador no encontrado: " + email);
				});
	}
}
