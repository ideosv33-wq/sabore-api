/*
 * Servicio de configuración, perfil y gestión administrativa de cuentas de usuario.
 */
package com.sabore.usuario;

import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.Rol;
import com.sabore.exception.CiYaExisteException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.pedido.PedidoService;
import com.sabore.plato.PlatoService;
import com.sabore.usuario.administrador.ClienteAdministradorResponse;
import com.sabore.usuario.administrador.FilterClienteAdministradorDTO;
import com.sabore.usuario.administrador.FilterLocalAdministradorDTO;
import com.sabore.usuario.administrador.LocalAdministradorResponse;
import com.sabore.usuario.administrador.UsuarioAdministradorItemResponse;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.cliente.ClienteResponse;
import com.sabore.usuario.cliente.UpdateClienteRequest;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;
import com.sabore.util.ImagenArchivoSupport;

import jakarta.persistence.criteria.Path;

@Service
public class ConfigUsuarioService {

	private static final String MSG_SOLO_ADMIN = "Solo un administrador puede acceder a este recurso";
	private static final String MSG_NO_BLOQUEAR_ADMIN = "No se puede bloquear un administrador";
	private static final String MSG_ROL_INVALIDO = "Solo se pueden gestionar cuentas de cliente o local";
	private static final String MSG_SIN_CAMPOS = "No hay campos para actualizar";

	private final ClienteRepository clienteRepository;
	private final LocalRepository localRepository;
	private final UsuarioRepository usuarioRepository;
	private final ImagenArchivoSupport imagenArchivoSupport;
	private final PedidoService pedidoService;
	private final PlatoService platoService;
	private final PasswordEncoder passwordEncoder;
	private final RoutingAPIsService routingAPIsService;

	public ConfigUsuarioService(
			ClienteRepository clienteRepository,
			LocalRepository localRepository,
			UsuarioRepository usuarioRepository,
			ImagenArchivoSupport imagenArchivoSupport,
			PedidoService pedidoService,
			PlatoService platoService,
			PasswordEncoder passwordEncoder,
			RoutingAPIsService routingAPIsService) {
		this.clienteRepository = clienteRepository;
		this.localRepository = localRepository;
		this.usuarioRepository = usuarioRepository;
		this.imagenArchivoSupport = imagenArchivoSupport;
		this.pedidoService = pedidoService;
		this.platoService = platoService;
		this.passwordEncoder = passwordEncoder;
		this.routingAPIsService = routingAPIsService;
	}

	@Transactional(readOnly = true)
	public ClienteResponse getClienteProfileForOwner(String principalEmail) {
		Cliente cliente = getClienteByEmailOrDeny(principalEmail);
		return ClienteResponse.from(cliente);
	}

	@Transactional
	public ClienteResponse updateCliente(
			String principalEmail, UpdateClienteRequest request, MultipartFile imagen) {
		Cliente cliente = getClienteByEmailOrDeny(principalEmail);
		boolean changed = false;

		if (request.password() != null) {
			cliente.setPasswordHash(passwordEncoder.encode(request.password()));
			changed = true;
		}
		if (request.nombre() != null) {
			cliente.setNombre(request.nombre());
			changed = true;
		}
		if (request.apellido() != null) {
			cliente.setApellido(request.apellido());
			changed = true;
		}
		if (request.fechaNacimiento() != null) {
			cliente.setFechaNacimiento(request.fechaNacimiento());
			changed = true;
		}
		if (request.ci() != null && !request.ci().equals(cliente.getCi())) {
			if (clienteRepository.existsByCiAndIdNot(request.ci(), cliente.getId())) {
				throw new CiYaExisteException("La cédula ya está registrada");
			}
			cliente.setCi(request.ci());
			changed = true;
		}
		if (request.direccion() != null) {
			Direccion direccion = request.direccion().toDireccion();
			routingAPIsService.validarDireccion(direccion);
			RoutingAPIsService.Coordenada coordenada = routingAPIsService.geocodificar(direccion);
			direccion.setLat(coordenada.lat());
			direccion.setLon(coordenada.lon());
			cliente.setDireccion(direccion);
			changed = true;
		}
		if (imagen != null && !imagen.isEmpty()) {
			updateFotoCliente(cliente, imagen);
			changed = true;
		}
		if (!changed) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MSG_SIN_CAMPOS);
		}

		return ClienteResponse.from(clienteRepository.save(cliente));
	}

	@Transactional(readOnly = true)
	public Page<ClienteAdministradorResponse> getAll(
			String principalEmail,
			FilterClienteAdministradorDTO filter,
			Pageable pageable,
			boolean incluirFoto) {
		assertAdministrador(principalEmail);
		FilterClienteAdministradorDTO criteria = filter != null ? filter : new FilterClienteAdministradorDTO();
		validateClienteFilter(criteria);
		Specification<Cliente> spec = buildClienteSpecification(criteria);
		return clienteRepository.findAll(spec, pageable)
				.map(cliente -> ClienteAdministradorResponse.from(cliente, incluirFoto, imagenArchivoSupport));
	}

	@Transactional(readOnly = true)
	public Page<LocalAdministradorResponse> getAll(
			String principalEmail,
			FilterLocalAdministradorDTO filter,
			Pageable pageable,
			boolean incluirFoto) {
		assertAdministrador(principalEmail);
		FilterLocalAdministradorDTO criteria = filter != null ? filter : new FilterLocalAdministradorDTO();
		validateLocalFilter(criteria);
		Specification<Local> spec = buildLocalSpecification(criteria);
		return localRepository.findAll(spec, pageable)
				.map(local -> LocalAdministradorResponse.from(local, incluirFoto, imagenArchivoSupport));
	}

	@Transactional
	public UsuarioAdministradorItemResponse blockUsuario(
			String principalEmail, Long id, boolean incluirFoto) {
		assertAdministrador(principalEmail);
		Usuario usuario = getUsuarioGestionableOrDeny(id);
		usuario.setEstado(EstadoUsuario.BLOQUEADO);
		usuarioRepository.save(usuario);
		if (usuario instanceof Local local) {
			applyLocalBlockCascade(local);
		}
		else if (usuario instanceof Cliente cliente) {
			pedidoService.rejectActivePedidosByClienteId(cliente.getId());
		}
		return toItemResponse(usuario, incluirFoto);
	}

	@Transactional
	public UsuarioAdministradorItemResponse unblockUsuario(
			String principalEmail, Long id, boolean incluirFoto) {
		assertAdministrador(principalEmail);
		Usuario usuario = getUsuarioGestionableOrDeny(id);
		usuario.setEstado(EstadoUsuario.HABILITADO);
		usuarioRepository.save(usuario);
		return toItemResponse(usuario, incluirFoto);
	}

	private Cliente getClienteByEmailOrDeny(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		Usuario usuario = usuarioRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado: " + email));
		if (usuario.getRol() != Rol.CLIENTE) {
			throw new AccessDeniedException("Solo un cliente puede acceder a este recurso");
		}
		if (!(usuario instanceof Cliente cliente)) {
			throw new AccessDeniedException("Solo un cliente puede acceder a este recurso");
		}
		return cliente;
	}

	private void updateFotoCliente(Cliente cliente, MultipartFile imagen) {
		String ext = ImagenArchivoSupport.resolveExtension(imagen);
		String relativePath = "usuarios/cliente/" + cliente.getEmail() + "/profile." + ext;
		String oldPath = cliente.getFotoPath();
		imagenArchivoSupport.saveImage(imagen, relativePath);
		if (oldPath != null && !oldPath.equals(relativePath)) {
			imagenArchivoSupport.deleteIfExists(oldPath);
		}
		cliente.setFotoPath(relativePath);
	}

	private Specification<Cliente> buildClienteSpecification(FilterClienteAdministradorDTO filter) {
		Specification<Cliente> spec = emptySpec();
		if (filter.getId() != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("id"), filter.getId()));
		}
		if (filter.getEmail() != null && !filter.getEmail().isBlank()) {
			spec = spec.and(likeIgnoreCase("email", filter.getEmail()));
		}
		if (filter.getEstado() != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("estado"), filter.getEstado()));
		}
		if (filter.getVerificado() != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("verificado"), filter.getVerificado()));
		}
		if (filter.getNombre() != null && !filter.getNombre().isBlank()) {
			spec = spec.and(likeIgnoreCase("nombre", filter.getNombre()));
		}
		if (filter.getApellido() != null && !filter.getApellido().isBlank()) {
			spec = spec.and(likeIgnoreCase("apellido", filter.getApellido()));
		}
		if (filter.getCi() != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("ci"), filter.getCi()));
		}
		if (filter.getCuponMin() != null) {
			spec = spec.and((root, query, cb) -> cb.ge(root.get("cupon"), filter.getCuponMin()));
		}
		if (filter.getCuponMax() != null) {
			spec = spec.and((root, query, cb) -> cb.le(root.get("cupon"), filter.getCuponMax()));
		}
		spec = spec.and(direccionSpecification(filter.getDepartamento(), filter.getLocalidad(), filter.getCalle(),
				filter.getNumero(), filter.getApto()));
		if (filter.getFechaNacimientoDesde() != null) {
			spec = spec.and((root, query, cb) ->
					cb.greaterThanOrEqualTo(root.get("fechaNacimiento"), filter.getFechaNacimientoDesde()));
		}
		if (filter.getFechaNacimientoHasta() != null) {
			spec = spec.and((root, query, cb) ->
					cb.lessThanOrEqualTo(root.get("fechaNacimiento"), filter.getFechaNacimientoHasta()));
		}
		if (filter.getCreadoEnDesde() != null) {
			spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("creadoEn"), filter.getCreadoEnDesde()));
		}
		if (filter.getCreadoEnHasta() != null) {
			spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("creadoEn"), filter.getCreadoEnHasta()));
		}
		return spec;
	}

	private Specification<Local> buildLocalSpecification(FilterLocalAdministradorDTO filter) {
		Specification<Local> spec = emptySpec();
		if (filter.getId() != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("id"), filter.getId()));
		}
		if (filter.getEmail() != null && !filter.getEmail().isBlank()) {
			spec = spec.and(likeIgnoreCase("email", filter.getEmail()));
		}
		if (filter.getEstado() != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("estado"), filter.getEstado()));
		}
		if (filter.getEstaHabilitado() != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("estaHabilitado"), filter.getEstaHabilitado()));
		}
		if (filter.getEstaDisponible() != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("estaDisponible"), filter.getEstaDisponible()));
		}
		if (filter.getNombre() != null && !filter.getNombre().isBlank()) {
			spec = spec.and(likeIgnoreCase("nombre", filter.getNombre()));
		}
		if (filter.getRazonSocial() != null && !filter.getRazonSocial().isBlank()) {
			spec = spec.and(likeIgnoreCase("razonSocial", filter.getRazonSocial()));
		}
		if (filter.getRut() != null && !filter.getRut().isBlank()) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("rut"), filter.getRut()));
		}
		if (filter.getNombreBanco() != null && !filter.getNombreBanco().isBlank()) {
			spec = spec.and(likeIgnoreCase("nombreBanco", filter.getNombreBanco()));
		}
		if (filter.getCuentaBancaria() != null && !filter.getCuentaBancaria().isBlank()) {
			spec = spec.and(likeIgnoreCase("cuentaBancaria", filter.getCuentaBancaria()));
		}
		if (filter.getMetodoPago() != null) {
			spec = spec.and((root, query, cb) -> {
				query.distinct(true);
				return cb.isMember(filter.getMetodoPago(), root.get("metodosDePago"));
			});
		}
		if (filter.getCalificacionMin() != null) {
			spec = spec.and((root, query, cb) ->
					cb.ge(root.get("promedioCalificacion"), filter.getCalificacionMin()));
		}
		if (filter.getCalificacionMax() != null) {
			spec = spec.and((root, query, cb) ->
					cb.le(root.get("promedioCalificacion"), filter.getCalificacionMax()));
		}
		if (filter.getComisionMin() != null) {
			spec = spec.and((root, query, cb) -> cb.ge(root.get("comision"), filter.getComisionMin()));
		}
		if (filter.getComisionMax() != null) {
			spec = spec.and((root, query, cb) -> cb.le(root.get("comision"), filter.getComisionMax()));
		}
		if (filter.getRangoKMMin() != null) {
			spec = spec.and((root, query, cb) -> cb.ge(root.get("rangoKM"), filter.getRangoKMMin()));
		}
		if (filter.getRangoKMMax() != null) {
			spec = spec.and((root, query, cb) -> cb.le(root.get("rangoKM"), filter.getRangoKMMax()));
		}
		if (filter.getPrecioKMMin() != null) {
			spec = spec.and((root, query, cb) -> cb.ge(root.get("precioKM"), filter.getPrecioKMMin()));
		}
		if (filter.getPrecioKMMax() != null) {
			spec = spec.and((root, query, cb) -> cb.le(root.get("precioKM"), filter.getPrecioKMMax()));
		}
		spec = spec.and(direccionSpecification(filter.getDepartamento(), filter.getLocalidad(), filter.getCalle(),
				filter.getNumero(), filter.getApto()));
		if (filter.getCreadoEnDesde() != null) {
			spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("creadoEn"), filter.getCreadoEnDesde()));
		}
		if (filter.getCreadoEnHasta() != null) {
			spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("creadoEn"), filter.getCreadoEnHasta()));
		}
		return spec;
	}

	private Usuario getUsuarioGestionableOrDeny(Long id) {
		Usuario usuario = usuarioRepository
				.findById(id)
				.orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado: " + id));
		if (usuario.getRol() == Rol.ADMINISTRADOR) {
			throw new AccessDeniedException(MSG_NO_BLOQUEAR_ADMIN);
		}
		if (usuario.getRol() != Rol.CLIENTE && usuario.getRol() != Rol.LOCAL) {
			throw new AccessDeniedException(MSG_ROL_INVALIDO);
		}
		return usuario;
	}

	private UsuarioAdministradorItemResponse toItemResponse(Usuario usuario, boolean incluirFoto) {
		if (usuario instanceof Cliente cliente) {
			return ClienteAdministradorResponse.from(cliente, incluirFoto, imagenArchivoSupport);
		}
		if (usuario instanceof Local local) {
			return LocalAdministradorResponse.from(local, incluirFoto, imagenArchivoSupport);
		}
		throw new AccessDeniedException(MSG_ROL_INVALIDO);
	}

	private void applyLocalBlockCascade(Local local) {
		if (local.getEstaDisponible() != DisponibilidadLocal.NO_DISPONIBLE) {
			local.setEstaDisponible(DisponibilidadLocal.NO_DISPONIBLE);
			localRepository.save(local);
		}
		platoService.markAllUnavailableByLocalId(local.getId());
		pedidoService.rejectActivePedidosByLocalId(local.getId());
	}

	private void assertAdministrador(String principalEmail) {
		String email = principalEmail.trim().toLowerCase(Locale.ROOT);
		Usuario usuario = usuarioRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado: " + email));
		if (usuario.getRol() != Rol.ADMINISTRADOR) {
			throw new AccessDeniedException(MSG_SOLO_ADMIN);
		}
	}

	private void validateClienteFilter(FilterClienteAdministradorDTO filter) {
		assertMaxGreaterOrEqual(filter.getCuponMin(), filter.getCuponMax(), "cupon");
		assertMaxGreaterOrEqual(filter.getFechaNacimientoDesde(), filter.getFechaNacimientoHasta(), "fechaNacimiento");
		assertMaxGreaterOrEqual(filter.getCreadoEnDesde(), filter.getCreadoEnHasta(), "creadoEn");
	}

	private void validateLocalFilter(FilterLocalAdministradorDTO filter) {
		assertMaxGreaterOrEqual(filter.getCalificacionMin(), filter.getCalificacionMax(), "calificacion");
		assertMaxGreaterOrEqual(filter.getComisionMin(), filter.getComisionMax(), "comision");
		assertMaxGreaterOrEqual(filter.getRangoKMMin(), filter.getRangoKMMax(), "rangoKM");
		assertMaxGreaterOrEqual(filter.getPrecioKMMin(), filter.getPrecioKMMax(), "precioKM");
		assertMaxGreaterOrEqual(filter.getCreadoEnDesde(), filter.getCreadoEnHasta(), "creadoEn");
	}

	private static <T> Specification<T> emptySpec() {
		return (root, query, cb) -> cb.conjunction();
	}

	private static <T extends Comparable<T>> void assertMaxGreaterOrEqual(T min, T max, String field) {
		if (min != null && max != null && min.compareTo(max) > 0) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, field + "Min no puede ser mayor que " + field + "Max");
		}
	}

	private static <T> Specification<T> likeIgnoreCase(String attribute, String value) {
		String pattern = "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
		return (root, query, cb) -> cb.like(cb.lower(root.get(attribute)), pattern);
	}

	private static <T> Specification<T> direccionSpecification(
			Departamento departamento,
			String localidad,
			String calle,
			Integer numero,
			Integer apto) {
		Specification<T> spec = emptySpec();
		if (departamento != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("direccion").get("departamento"), departamento));
		}
		if (localidad != null && !localidad.isBlank()) {
			spec = spec.and(direccionLike("localidad", localidad));
		}
		if (calle != null && !calle.isBlank()) {
			spec = spec.and(direccionLike("calle", calle));
		}
		if (numero != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("direccion").get("numero"), numero));
		}
		if (apto != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("direccion").get("apto"), apto));
		}
		return spec;
	}

	private static <T> Specification<T> direccionLike(String field, String value) {
		String pattern = "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
		return (root, query, cb) -> {
			Path<String> path = root.get("direccion").get(field);
			return cb.like(cb.lower(path), pattern);
		};
	}
}
