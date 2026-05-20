/*
 * Servicio de aplicación del módulo autenticación.
 * Valida credenciales contra UsuarioRepository y emite un JWT con el email como subject.
 */
package com.sabore.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.exception.InvalidCredentialsException;
import com.sabore.exception.UsuarioBloqueadoException;
import com.sabore.config.JwtProperties;
import com.sabore.service.JwtService;
import com.sabore.model.enums.EstadoUsuario;
import com.sabore.repository.UsuarioRepository;

@Service
public class AuthService {

	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final JwtProperties jwtProperties;

	public AuthService(
			UsuarioRepository usuarioRepository,
			PasswordEncoder passwordEncoder,
			JwtService jwtService,
			JwtProperties jwtProperties) {
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.jwtProperties = jwtProperties;
	}

	// Método para iniciar sesión
	@Transactional(readOnly = true)
	public LoginResult login(String email, String rawPassword) {
		String normalizedEmail = email.trim().toLowerCase();
		
		// Por razones de seguridad aunque el usuario no exista, se dice que las credenciales son incorrectas
		var usuario = usuarioRepository
				.findByEmail(normalizedEmail)
				.orElseThrow(() -> new InvalidCredentialsException("Email o contraseña incorrectos"));

		if (!passwordEncoder.matches(rawPassword, usuario.getPasswordHash())) {
			throw new InvalidCredentialsException("Email o contraseña incorrectos");
		}

		if (usuario.getEstado() == EstadoUsuario.BLOQUEADO) {
			throw new UsuarioBloqueadoException("La cuenta está bloqueada");
		}

		// si todo es correcto le doy un token al usuario
		String token = jwtService.generateToken(usuario.getEmail());
		return new LoginResult(token, jwtProperties.getExpirationMs());
	}

	public record LoginResult(String accessToken, long expiresInMs) {
	}

}
