/*
 * Servicio de aplicación del módulo autenticación.
 * Valida credenciales contra UsuarioRepository y emite un JWT con el email como subject.
 */
package com.sabore.auth;

import com.sabore.usuario.NotificacionService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.config.JwtProperties;
import com.sabore.usuario.administrador.AdministradorResponse;
import com.sabore.usuario.cliente.ClienteResponse;
import com.sabore.usuario.local.LocalResponse;
import com.sabore.exception.CodigoExpiradoException;
import com.sabore.exception.CodigoInvalidoException;
import com.sabore.exception.InvalidCredentialsException;
import com.sabore.exception.UsuarioBloqueadoException;
import com.sabore.exception.UsuarioNoVerificadoException;
import com.sabore.usuario.administrador.Administrador;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.CodigoVerificacion;
import com.sabore.enums.EstadoUsuario;
import com.sabore.usuario.administrador.AdministradorRepository;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.CodigoActivacionRepository;
import com.sabore.usuario.local.LocalRepository;
import com.sabore.usuario.UsuarioRepository;

import java.util.Optional;

@Service
public class AuthService {

	private final UsuarioRepository usuarioRepository;
	private final ClienteRepository clienteRepository;
	private final LocalRepository localRepository;
	private final AdministradorRepository administradorRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final JwtProperties jwtProperties;
	private final CodigoActivacionRepository codigoActivacionRepository;
	private final NotificacionService notificacionService;

	public AuthService(
			UsuarioRepository usuarioRepository,
			ClienteRepository clienteRepository,
			LocalRepository localRepository,
			AdministradorRepository administradorRepository,
			PasswordEncoder passwordEncoder,
			JwtService jwtService,
			JwtProperties jwtProperties,
			CodigoActivacionRepository codigoActivacionRepository,
			NotificacionService notificacionService) {
		this.usuarioRepository = usuarioRepository;
		this.clienteRepository = clienteRepository;
		this.localRepository = localRepository;
		this.administradorRepository = administradorRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.jwtProperties = jwtProperties;
		this.codigoActivacionRepository = codigoActivacionRepository;
		this.notificacionService = notificacionService;
	}

	@Transactional(readOnly = true)
	public LoginResponseCliente login(String email, String rawPassword) {
		var usuario = clienteRepository
				.findByEmail(email.trim().toLowerCase())
				.orElseThrow(() -> new InvalidCredentialsException("Email o contraseña incorrectos"));

		if (!passwordEncoder.matches(rawPassword, usuario.getPasswordHash())) {
			throw new InvalidCredentialsException("Email o contraseña incorrectos");
		}

		if (!usuario.isVerificado()) {
			throw new UsuarioNoVerificadoException("Cuenta no verificada");
		}

		if (usuario.getEstado() == EstadoUsuario.BLOQUEADO) {
			throw new UsuarioBloqueadoException("La cuenta está bloqueada");
		}

		String token = jwtService.generateToken(usuario.getEmail());

		ClienteResponse clienteResponse = ClienteResponse.from(usuario);

		return new LoginResponseCliente(
				token,
				"Bearer",
				jwtProperties.getExpirationMs(),
				clienteResponse);
	}

	@Transactional(readOnly = true)
	public LoginResponseLocal loginLocal(String email, String rawPassword) {
		var usuario = localRepository
				.findByEmail(email.trim().toLowerCase())
				.orElseThrow(() -> new InvalidCredentialsException("Email o contraseña incorrectos"));

		if (!passwordEncoder.matches(rawPassword, usuario.getPasswordHash())) {
			throw new InvalidCredentialsException("Email o contraseña incorrectos");
		}

		if (usuario.getEstado() == EstadoUsuario.BLOQUEADO) {
			throw new UsuarioBloqueadoException("La cuenta está bloqueada");
		}

		String token = jwtService.generateToken(usuario.getEmail());

		LocalResponse localResponse = LocalResponse.from(usuario);

		return new LoginResponseLocal(
				token,
				"Bearer",
				jwtProperties.getExpirationMs(),
				localResponse);
	}

	@Transactional(readOnly = true)
	public LoginResponseAdministrador loginAdministrador(String email, String rawPassword) {
		var administrador = administradorRepository
				.findByEmail(email.trim().toLowerCase())
				.orElseThrow(() -> new InvalidCredentialsException("Email o contraseña incorrectos"));

		if (!passwordEncoder.matches(rawPassword, administrador.getPasswordHash())) {
			throw new InvalidCredentialsException("Email o contraseña incorrectos");
		}

		if (administrador.getEstado() == EstadoUsuario.BLOQUEADO) {
			throw new UsuarioBloqueadoException("La cuenta está bloqueada");
		}

		String token = jwtService.generateToken(administrador.getEmail());

		return new LoginResponseAdministrador(
				token,
				"Bearer",
				jwtProperties.getExpirationMs(),
				AdministradorResponse.from(administrador));
	}

	@Transactional
	public AdministradorResponse changeAdministradorPassword(String principalEmail, String newPassword) {
		Administrador administrador = getAdministradorByEmailOrDeny(principalEmail);
		administrador.setPasswordHash(passwordEncoder.encode(newPassword));
		administrador.setDebeCambiarContrasena(false);
		administrador = administradorRepository.save(administrador);
		return AdministradorResponse.from(administrador);
	}

	private Administrador getAdministradorByEmailOrDeny(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		return administradorRepository
				.findByEmail(email)
				.orElseThrow(() -> new AccessDeniedException("Solo un administrador puede acceder a este recurso"));
	}

	@Transactional(noRollbackFor = {CodigoInvalidoException.class, CodigoExpiradoException.class})
	public ActivacionResponse verificarUsuario(VerificarUsuarioDTO request) {
		Optional<CodigoVerificacion> codigoOptional = codigoActivacionRepository.findById(request.codigo());

		if(codigoOptional.isEmpty()){
			notificacionService.enviarMailVerificacion(request.email());
			throw new CodigoInvalidoException("El codigo es invalida y se mando otro");
		}
		CodigoVerificacion codigo = codigoOptional.get();


		if (codigo.estaExpirado()) {
			notificacionService.enviarMailVerificacion(request.email());
			throw new CodigoExpiradoException("El código esta expirado");
		}
		else {
			Cliente cliente = (Cliente) codigo.getUsuario();
			cliente.setVerificado(true);
		}
		codigoActivacionRepository.delete(codigo);

		String token = jwtService.generateToken(request.email());
		long expirationMs = jwtProperties.getExpirationMs();

		return new ActivacionResponse(token, "Bearer", expirationMs);
	}
}
