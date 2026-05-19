/*
 * Servicio de aplicación del módulo clientes: registro, CRUD, baja lógica y foto de perfil.
 */
package com.sabore.service;

import java.security.SecureRandom;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.model.Cliente;
import com.sabore.model.Direccion;
import com.sabore.repository.ClienteRepository;
import com.sabore.repository.UsuarioRepository;
import com.sabore.repository.AdministradorRepository;
import com.sabore.dto.cliente.CreateClienteRequest;
import com.sabore.dto.cliente.DireccionRequest;
import com.sabore.dto.cliente.UpdateClienteRequest;
import com.sabore.model.enums.EstadoUsuario;
import com.sabore.exception.CiYaExisteException;
import com.sabore.exception.EmailYaExisteException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.service.AlmacenamientoAvatarUsuarioService;

@Service
public class ClienteService {

	private static final String CODIGO_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
	private static final SecureRandom RANDOM = new SecureRandom();

	private final ClienteRepository clienteRepository;
	private final AdministradorRepository administradorRepository;
	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;
	private final AlmacenamientoAvatarUsuarioService almacenamientoAvatarUsuarioService;

	public ClienteService(
			ClienteRepository clienteRepository,
			AdministradorRepository administradorRepository,
			UsuarioRepository usuarioRepository,
			PasswordEncoder passwordEncoder,
			AlmacenamientoAvatarUsuarioService almacenamientoAvatarUsuarioService) {
		this.clienteRepository = clienteRepository;
		this.administradorRepository = administradorRepository;
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
		this.almacenamientoAvatarUsuarioService = almacenamientoAvatarUsuarioService;
	}

	@Transactional
	public Cliente registerCliente(CreateClienteRequest request) {
		String email = request.email().trim().toLowerCase();
		if (usuarioRepository.existsByEmail(email)) {
			throw new EmailYaExisteException("El email ya está en uso: " + email);
		}
		if (clienteRepository.existsByCi(request.ci())) {
			throw new CiYaExisteException("La cédula ya está en uso: " + request.ci());
		}
		Cliente cliente = new Cliente(
				email,
				passwordEncoder.encode(request.password()),
				request.nombre().trim(),
				request.apellido().trim(),
				request.ci(),
				request.direccion().toDireccion(),
				request.fechaNacimiento(),
				generateCodigoVerificacion());
		try {
			return clienteRepository.save(cliente);
		}
		catch (DataIntegrityViolationException e) {
			throw mapIntegrityViolation(e, email, request.ci());
		}
	}

	@Transactional(readOnly = true)
	public List<Cliente> getAllClientesForAdmin(String principalEmail) {
		findAdministradorOrDeny(principalEmail);
		return clienteRepository.findAll();
	}

	@Transactional(readOnly = true)
	public Cliente getClienteByIdForOwner(Long id, String principalEmail) {
		Cliente cliente = clienteRepository
				.findById(id)
				.orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado: id=" + id));
		assertOwner(cliente, principalEmail);
		return cliente;
	}

	@Transactional(readOnly = true)
	public Cliente getClienteByEmail(String email) {
		return clienteRepository
				.findByEmail(email.trim().toLowerCase())
				.orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado: " + email));
	}

	@Transactional
	public Cliente updateCurrentCliente(String principalEmail, UpdateClienteRequest request) {
		Cliente cliente = getClienteByEmail(principalEmail);
		if (request.password() != null && !request.password().isBlank()) {
			cliente.setPasswordHash(passwordEncoder.encode(request.password()));
		}
		if (request.nombre() != null && !request.nombre().isBlank()) {
			cliente.setNombre(request.nombre().trim());
		}
		if (request.apellido() != null && !request.apellido().isBlank()) {
			cliente.setApellido(request.apellido().trim());
		}
		if (request.direccion() != null) {
			applyDireccion(cliente, request.direccion());
		}
		if (request.fechaNacimiento() != null) {
			cliente.setFechaNacimiento(request.fechaNacimiento());
		}
		return clienteRepository.save(cliente);
	}

	@Transactional
	public Cliente updateCurrentClienteFoto(String principalEmail, MultipartFile foto) {
		Cliente cliente = getClienteByEmail(principalEmail);
		almacenamientoAvatarUsuarioService.deleteAvatarIfExists(cliente.getFotoPath());
		String relativePath =
				almacenamientoAvatarUsuarioService.storeAvatarCliente(cliente.getId(), foto);
		cliente.setFotoPath(relativePath);
		return clienteRepository.save(cliente);
	}

	@Transactional(readOnly = true)
	public String getCurrentClienteFotoPath(String principalEmail) {
		return getClienteByEmail(principalEmail).getFotoPath();
	}

	@Transactional
	public void blockCurrentCliente(String principalEmail) {
		Cliente cliente = getClienteByEmail(principalEmail);
		cliente.setEstado(EstadoUsuario.BLOQUEADO);
		clienteRepository.save(cliente);
	}

	private static void applyDireccion(Cliente cliente, DireccionRequest request) {
		Direccion direccion = cliente.getDireccion();
		if (request.departamento() != null) {
			direccion.setDepartamento(request.departamento());
		}
		if (request.localidad() != null && !request.localidad().isBlank()) {
			direccion.setLocalidad(request.localidad().trim());
		}
		if (request.calle() != null && !request.calle().isBlank()) {
			direccion.setCalle(request.calle().trim());
		}
		if (request.numero() != null) {
			direccion.setNumero(request.numero());
		}
		if (request.apto() != null) {
			direccion.setApto(request.apto());
		}
	}

	private static void assertOwner(Cliente cliente, String principalEmail) {
		if (!cliente.getEmail().equalsIgnoreCase(principalEmail.trim())) {
			throw new AccessDeniedException("Solo puedes acceder a tu propia cuenta de cliente");
		}
	}

	private void findAdministradorOrDeny(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		administradorRepository
				.findByEmail(email)
				.orElseThrow(() -> {
					if (usuarioRepository.existsByEmail(email)) {
						return new AccessDeniedException("Solo un administrador puede acceder a este recurso");
					}
					return new UsuarioNotFoundException("Administrador no encontrado: " + email);
				});
	}

	private static String generateCodigoVerificacion() {
		StringBuilder sb = new StringBuilder(8);
		for (int i = 0; i < 8; i++) {
			sb.append(CODIGO_CHARS.charAt(RANDOM.nextInt(CODIGO_CHARS.length())));
		}
		return sb.toString();
	}

	private static RuntimeException mapIntegrityViolation(
			DataIntegrityViolationException e, String email, Long ci) {
		String message = e.getMostSpecificCause().getMessage();
		if (message != null) {
			String lower = message.toLowerCase();
			if (lower.contains("email") || lower.contains("uk_usuarios_email")) {
				return new EmailYaExisteException("El email ya está en uso: " + email);
			}
			if (lower.contains("ci") || lower.contains("uk_clientes_ci")) {
				return new CiYaExisteException("La cédula ya está en uso: " + ci);
			}
		}
		return e;
	}
}
