/*
 * Servicio de aplicación del módulo usuarios.
 * Registro, listado, consulta, actualización y borrado con reglas de propiedad y hash de contraseña.
 */
package com.sabore.users;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.users.errors.UserNotFoundException;
import com.sabore.users.errors.UsernameAlreadyExistsException;

@Service
public class UserService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional
	public User register(String username, String rawPassword) {
		if (userRepository.existsByUsername(username)) {
			throw new UsernameAlreadyExistsException("Nombre de usuario ya en uso: " + username);
		}
		User user = new User(username, passwordEncoder.encode(rawPassword));
		try {
			return userRepository.save(user);
		}
		catch (DataIntegrityViolationException e) {
			throw new UsernameAlreadyExistsException("Nombre de usuario ya en uso: " + username);
		}
	}

	@Transactional(readOnly = true)
	public List<User> findAll() {
		return userRepository.findAll();
	}

	@Transactional(readOnly = true)
	public User getByIdForOwner(Long id, String principalUsername) {
		User user = userRepository.findById(id).orElseThrow(() -> new UserNotFoundException("Usuario no encontrado: id=" + id));
		assertOwner(user, principalUsername);
		return user;
	}

	@Transactional(readOnly = true)
	public User getByUsername(String principalUsername) {
		return userRepository
				.findByUsername(principalUsername)
				.orElseThrow(() -> new UserNotFoundException("Usuario no encontrado: " + principalUsername));
	}

	@Transactional
	public User update(Long id, String principalUsername, String newUsername, String newRawPassword) {
		User user = userRepository.findById(id).orElseThrow(() -> new UserNotFoundException("Usuario no encontrado: id=" + id));
		assertOwner(user, principalUsername);

		if (newUsername != null && !newUsername.equals(user.getUsername())) {
			if (userRepository.existsByUsername(newUsername)) {
				throw new UsernameAlreadyExistsException("Nombre de usuario ya en uso: " + newUsername);
			}
			user.setUsername(newUsername);
		}
		if (newRawPassword != null && !newRawPassword.isBlank()) {
			user.setPasswordHash(passwordEncoder.encode(newRawPassword));
		}
		try {
			return userRepository.save(user);
		}
		catch (DataIntegrityViolationException e) {
			throw new UsernameAlreadyExistsException("Nombre de usuario ya en uso");
		}
	}

	@Transactional
	public void deleteForOwner(Long id, String principalUsername) {
		User user = userRepository.findById(id).orElseThrow(() -> new UserNotFoundException("Usuario no encontrado: id=" + id));
		assertOwner(user, principalUsername);
		userRepository.delete(user);
	}

	private static void assertOwner(User user, String principalUsername) {
		if (!user.getUsername().equals(principalUsername)) {
			throw new AccessDeniedException("Solo puedes acceder a tu propia cuenta de usuario");
		}
	}
}
