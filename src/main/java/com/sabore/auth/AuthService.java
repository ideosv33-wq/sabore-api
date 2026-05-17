/*
 * Servicio de aplicación del módulo autenticación.
 * Valida credenciales contra UserRepository y emite un JWT con el username como subject.
 */
package com.sabore.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.auth.errors.InvalidCredentialsException;
import com.sabore.config.JwtProperties;
import com.sabore.security.JwtService;
import com.sabore.users.UserRepository;

@Service
public class AuthService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final JwtProperties jwtProperties;

	public AuthService(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			JwtService jwtService,
			JwtProperties jwtProperties) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.jwtProperties = jwtProperties;
	}

	@Transactional(readOnly = true)
	public LoginResult login(String username, String rawPassword) {
		var user = userRepository
				.findByUsername(username)
				.orElseThrow(() -> new InvalidCredentialsException("Usuario o contraseña incorrectos"));
		if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
			throw new InvalidCredentialsException("Usuario o contraseña incorrectos");
		}
		String token = jwtService.generateToken(user.getUsername());
		return new LoginResult(token, jwtProperties.getExpirationMs());
	}

	public record LoginResult(String accessToken, long expiresInMs) {
	}
}
