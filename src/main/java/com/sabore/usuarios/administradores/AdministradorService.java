/*
 * Servicio del administrador: consulta del perfil y cambio de contraseña (sin registro público).
 */
package com.sabore.usuarios.administradores;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.usuarios.UsuarioRepository;
import com.sabore.usuarios.errors.UsuarioNotFoundException;

@Service
public class AdministradorService {

	private final AdministradorRepository administradorRepository;
	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;

	public AdministradorService(
			AdministradorRepository administradorRepository,
			UsuarioRepository usuarioRepository,
			PasswordEncoder passwordEncoder) {
		this.administradorRepository = administradorRepository;
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional(readOnly = true)
	public Administrador getAdministradorByEmail(String principalEmail) {
		return findAdministradorOrDeny(principalEmail);
	}

	@Transactional
	public Administrador updateAdministradorPassword(String principalEmail, String newRawPassword) {
		Administrador administrador = findAdministradorOrDeny(principalEmail);
		administrador.setPasswordHash(passwordEncoder.encode(newRawPassword));
		return administradorRepository.save(administrador);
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
