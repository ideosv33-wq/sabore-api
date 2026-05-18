/*
 * Servicio de aplicación del módulo autenticación.
 * Valida credenciales contra UsuarioRepository y emite un JWT con el email como subject.
 */
package com.sabore.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.auth.errors.InvalidCredentialsException;
import com.sabore.auth.errors.UsuarioBloqueadoException;
import com.sabore.config.JwtProperties;
import com.sabore.security.JwtService;
import com.sabore.usuarios.enums.EstadoUsuario;
import com.sabore.usuarios.UsuarioRepository;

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

	@Transactional(readOnly = true)
	public LoginResult login(String email, String rawPassword) {
		String normalizedEmail = email.trim().toLowerCase();
		var usuario = usuarioRepository
				.findByEmail(normalizedEmail)
				.orElseThrow(() -> new InvalidCredentialsException("Email o contraseña incorrectos"));
		if (usuario.getEstado() == EstadoUsuario.BLOQUEADO) {
			throw new UsuarioBloqueadoException("La cuenta está bloqueada");
		}
		if (!passwordEncoder.matches(rawPassword, usuario.getPasswordHash())) {
			throw new InvalidCredentialsException("Email o contraseña incorrectos");
		}
		String token = jwtService.generateToken(usuario.getEmail());
		return new LoginResult(token, jwtProperties.getExpirationMs());
	}

	public record LoginResult(String accessToken, long expiresInMs) {
	}
}
