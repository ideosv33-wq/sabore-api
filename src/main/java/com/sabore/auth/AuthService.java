/*
 * Servicio de aplicación del módulo autenticación.
 * Valida credenciales contra UsuarioRepository y emite un JWT con el username como subject.
 */
package com.sabore.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.auth.errors.InvalidCredentialsException;
import com.sabore.config.JwtProperties;
import com.sabore.security.JwtService;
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
	public LoginResult login(String username, String rawPassword) {
		var usuario = usuarioRepository
				.findByUsername(username)
				.orElseThrow(() -> new InvalidCredentialsException("Usuario o contraseña incorrectos"));
		if (!passwordEncoder.matches(rawPassword, usuario.getPasswordHash())) {
			throw new InvalidCredentialsException("Usuario o contraseña incorrectos");
		}
		String token = jwtService.generateToken(usuario.getUsername());
		return new LoginResult(token, jwtProperties.getExpirationMs());
	}

	public record LoginResult(String accessToken, long expiresInMs) {
	}
}
