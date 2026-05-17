/*
 * Servicio de aplicación del módulo usuarios.
 * Registro, listado, consulta, actualización y borrado con reglas de propiedad y hash de contraseña.
 */
package com.sabore.usuarios;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.usuarios.errors.NombreUsuarioYaExisteException;
import com.sabore.usuarios.errors.UsuarioNotFoundException;

@Service
public class UsuarioService {

	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;

	public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public Usuario registerUsuario(String username, String rawPassword) {
		if (usuarioRepository.existsByUsername(username)) {
			throw new NombreUsuarioYaExisteException("Nombre de usuario ya en uso: " + username);
		}
		Usuario usuario = new Usuario(username, passwordEncoder.encode(rawPassword));
		try {
			return usuarioRepository.save(usuario);
		}
		catch (DataIntegrityViolationException e) {
			throw new NombreUsuarioYaExisteException("Nombre de usuario ya en uso: " + username);
		}
	}

	@Transactional(readOnly = true)
	public List<Usuario> getAllUsuarios() {
		return usuarioRepository.findAll();
	}

	@Transactional(readOnly = true)
	public Usuario getUsuarioByIdForOwner(Long id, String principalUsername) {
		Usuario usuario = usuarioRepository
				.findById(id)
				.orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado: id=" + id));
		assertOwner(usuario, principalUsername);
		return usuario;
	}

	@Transactional(readOnly = true)
	public Usuario getUsuarioByUsername(String principalUsername) {
		return usuarioRepository
				.findByUsername(principalUsername)
				.orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado: " + principalUsername));
	}

	@Transactional
	public Usuario updateUsuario(Long id, String principalUsername, String newUsername, String newRawPassword) {
		Usuario usuario = usuarioRepository
				.findById(id)
				.orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado: id=" + id));
		assertOwner(usuario, principalUsername);

		if (newUsername != null && !newUsername.equals(usuario.getUsername())) {
			if (usuarioRepository.existsByUsername(newUsername)) {
				throw new NombreUsuarioYaExisteException("Nombre de usuario ya en uso: " + newUsername);
			}
			usuario.setUsername(newUsername);
		}
		if (newRawPassword != null && !newRawPassword.isBlank()) {
			usuario.setPasswordHash(passwordEncoder.encode(newRawPassword));
		}
		try {
			return usuarioRepository.save(usuario);
		}
		catch (DataIntegrityViolationException e) {
			throw new NombreUsuarioYaExisteException("Nombre de usuario ya en uso");
		}
	}

	@Transactional
	public void deleteUsuarioForOwner(Long id, String principalUsername) {
		Usuario usuario = usuarioRepository
				.findById(id)
				.orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado: id=" + id));
		assertOwner(usuario, principalUsername);
		usuarioRepository.delete(usuario);
	}

	private static void assertOwner(Usuario usuario, String principalUsername) {
		if (!usuario.getUsername().equals(principalUsername)) {
			throw new AccessDeniedException("Solo puedes acceder a tu propia cuenta de usuario");
		}
	}
}
