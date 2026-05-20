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
import com.sabore.dto.cliente.ClienteResponse;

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
        
        ClienteResponse clienteResponse = null;
        if (usuario instanceof com.sabore.model.Cliente cliente) {
            clienteResponse = ClienteResponse.from(cliente);
        }

        // 1. Fix: Actually return the instance here
        return new LoginResult(token, jwtProperties.getExpirationMs(), clienteResponse);
    } // 2. Fix: Close the login method properly

    // 3. Fix: Keep only ONE unified record definition here at the class level
    public record LoginResult(String accessToken, long expiresInMs, ClienteResponse usuario) {
    }
}