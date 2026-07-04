/*
 * Servicio de configuración y perfil de cuentas de usuario.
 */
package com.sabore.usuario;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import com.sabore.auth.VerificarUsuarioDTO;
import com.sabore.exception.CodigoExpiradoException;
import com.sabore.exception.CodigoInvalidoException;
import com.sabore.usuario.local.LocalResponse;
import com.sabore.usuario.local.UpdateLocalRequest;
import jakarta.mail.MessagingException;
import org.aspectj.weaver.ast.Not;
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

import com.sabore.enums.ClienteDelLocalOrdenamiento;
import com.sabore.enums.Departamento;
import com.sabore.enums.RangoPedidos;
import com.sabore.enums.Rol;
import com.sabore.calificacion.CalificacionGlobalResponse;
import com.sabore.calificacion.CalificacionService;
import com.sabore.exception.CiYaExisteException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.pedido.PedidoRepository;
import com.sabore.usuario.administrador.ClienteAdministradorResponse;
import com.sabore.usuario.administrador.FilterClienteAdministradorDTO;
import com.sabore.usuario.administrador.FilterLocalAdministradorDTO;
import com.sabore.usuario.administrador.LocalAdministradorResponse;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.cliente.ClienteResponse;
import com.sabore.usuario.cliente.UpdateClienteRequest;
import com.sabore.usuario.local.ClienteDelLocalResponse;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;
import com.sabore.util.ImagenArchivoSupport;

import jakarta.persistence.criteria.Path;

@Service
public class ConfigUsuarioService {

	private static final String MSG_SOLO_ADMIN = "Solo un administrador puede acceder a este recurso";
	private static final String MSG_SIN_CAMPOS = "No hay campos para actualizar";

	private final ClienteRepository clienteRepository;
	private final LocalRepository localRepository;
	private final UsuarioRepository usuarioRepository;
	private final PedidoRepository pedidoRepository;
	private final ImagenArchivoSupport imagenArchivoSupport;
	private final PasswordEncoder passwordEncoder;
	private final RoutingAPIsService routingAPIsService;
	private final NotificacionService notificacionService;
	private final CodigoActivacionRepository codigoActivacionRepository;
	private final CalificacionService calificacionService;

	public ConfigUsuarioService(
			ClienteRepository clienteRepository,
			LocalRepository localRepository,
			UsuarioRepository usuarioRepository,
			PedidoRepository pedidoRepository,
			ImagenArchivoSupport imagenArchivoSupport,
			PasswordEncoder passwordEncoder,
			RoutingAPIsService routingAPIsService,
			NotificacionService notificacionService,
			CodigoActivacionRepository codigoActivacionRepository,
			CalificacionService calificacionService) {
		this.clienteRepository = clienteRepository;
		this.localRepository = localRepository;
		this.usuarioRepository = usuarioRepository;
		this.pedidoRepository = pedidoRepository;
		this.imagenArchivoSupport = imagenArchivoSupport;
		this.passwordEncoder = passwordEncoder;
		this.routingAPIsService = routingAPIsService;
		this.notificacionService = notificacionService;
		this.codigoActivacionRepository = codigoActivacionRepository;
		this.calificacionService = calificacionService;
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

	@Transactional
	public LocalResponse updateLocal(
            String principalEmail, UpdateLocalRequest request, MultipartFile imagen) {

		Local local = getLocalByEmailOrDeny(principalEmail);
		boolean changed = false;

		if (request.password() != null) {
			local.setPasswordHash(passwordEncoder.encode(request.password()));
			changed = true;
		}

		if (request.nombre() != null) {
			local.setNombre(request.nombre());
			changed = true;
		}

		if(request.rangoKM() != null) {
			local.setRangoKM(request.rangoKM());
			changed = true;
		}

		if(request.precioKM() != null) {
			local.setPrecioKM(request.precioKM());
		}


		if (request.direccion() != null) {
			Direccion direccion = request.direccion().toDireccion();
			routingAPIsService.validarDireccion(direccion);
			RoutingAPIsService.Coordenada coordenada = routingAPIsService.geocodificar(direccion);
			direccion.setLat(coordenada.lat());
			direccion.setLon(coordenada.lon());
			local.setDireccion(direccion);
			changed = true;
		}

		if (imagen != null && !imagen.isEmpty()) {
			updateFotoLocal(local, imagen);
			changed = true;
		}
		if (!changed) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, MSG_SIN_CAMPOS);
		}

		return LocalResponse.from(localRepository.save(local));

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
		Page<Cliente> page = clienteRepository.findAll(spec, pageable);
		Map<Long, CalificacionGlobalResponse> calificaciones = calificacionService.calificacionGlobalPorClienteIds(
				page.getContent().stream().map(cliente -> cliente.getId()).collect(Collectors.toList()));
		CalificacionGlobalResponse vacia = calificacionService.calificacionGlobalVacia();
		return page.map(cliente -> ClienteAdministradorResponse.from(
				cliente,
				incluirFoto,
				imagenArchivoSupport,
				calificaciones.getOrDefault(cliente.getId(), vacia)));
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
		Page<Local> page = localRepository.findAll(spec, pageable);
		Map<Long, CalificacionGlobalResponse> calificaciones = calificacionService.calificacionGlobalPorLocalIds(
				page.getContent().stream().map(local -> local.getId()).collect(Collectors.toList()));
		CalificacionGlobalResponse vacia = calificacionService.calificacionGlobalVacia();
		return page.map(local -> LocalAdministradorResponse.from(
				local,
				incluirFoto,
				imagenArchivoSupport,
				calificaciones.getOrDefault(local.getId(), vacia)));
	}

	@Transactional(readOnly = true)
	public Page<ClienteDelLocalResponse> getClientesDelLocal(
			String principalEmail,
			Departamento departamento,
			RangoPedidos rango,
			ClienteDelLocalOrdenamiento orden,
			Pageable pageable) {
		String email = principalEmail.trim().toLowerCase();
		Usuario usuario = usuarioRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Local no encontrado: " + email));
		if (usuario.getRol() != Rol.LOCAL || !(usuario instanceof Local local)) {
			throw new AccessDeniedException("Solo un local puede acceder a este recurso");
		}

		String departamentoFiltro = departamento != null ? departamento.name() : "";
		long min = -1L;
		long max = Integer.MAX_VALUE;
		if (rango != null) {
			switch (rango) {
				case HASTA_5 -> max = 5L;
				case MAS_DE_5 -> min = 5L;
				case MAS_DE_20 -> min = 20L;
			}
		}
		ClienteDelLocalOrdenamiento ordenFiltro = orden != null ? orden : ClienteDelLocalOrdenamiento.NOMBRE_ASC;

		return pedidoRepository.findClientesDelLocal(
				local.getId(), departamentoFiltro, min, max, ordenFiltro, pageable);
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

	private Local getLocalByEmailOrDeny(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		Local local = localRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Local no encontrado: " + email));
		if (local.getRol() != Rol.LOCAL) {
			throw new AccessDeniedException("Solo un local puede acceder a este recurso");
		}
		return local;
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

	private void updateFotoLocal(Local local, MultipartFile imagen) {
		String ext = ImagenArchivoSupport.resolveExtension(imagen);
		String relativePath = "usuarios/local" + local.getEmail() + "/profile." + ext;
		String oldPath = local.getFotoPath();
		imagenArchivoSupport.saveImage(imagen, relativePath);
		if(oldPath != null && !oldPath.equals(relativePath)) {
			imagenArchivoSupport.deleteIfExists(oldPath);
		}
		local.setFotoPath(relativePath);
	}

	public void recoverPass(String principalEmail) throws MessagingException {
		/* esto setea un nuevo codigo en la tabla y se manda al correo */
		notificacionService.enviarMailRecuperacion(principalEmail);
	}

	@Transactional
	public void updatePassCliente(RecuperarContrasenaDTO request){
		clienteRepository.findByEmail(request.email()).orElseThrow(() -> new UsuarioNotFoundException("Cliente no existe."));
		updatePass(request);
	}

	@Transactional
	public void updatePassLocal(RecuperarContrasenaDTO request){
		localRepository.findByEmail(request.email()).orElseThrow(() -> new UsuarioNotFoundException("Local no existe."));
		updatePass(request);
	}

	@Transactional
	public void updatePass(RecuperarContrasenaDTO request){

		// me aseguro de que el codigo de verficacion existe
		CodigoVerificacion codigo = codigoActivacionRepository
				.findById(request.codigo())
				.orElseThrow(() -> new CodigoInvalidoException("Código no valido"));

		// me aseguro de que que no intentan cambiar la contraseña de otro usuario
		Usuario usuarioFromCodigo = codigo.getUsuario();
		if(!Objects.equals(usuarioFromCodigo.getEmail(), request.email())){
			throw new AccessDeniedException("El codigo no pertence al usuario");
		}


		if (codigo.estaExpirado()) {
			throw new CodigoExpiradoException("El código esta expirado");
		}

		// ya no necesito el codsigo
		codigoActivacionRepository.delete(codigo);

		usuarioFromCodigo.setPasswordHash(passwordEncoder.encode(request.password()));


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
