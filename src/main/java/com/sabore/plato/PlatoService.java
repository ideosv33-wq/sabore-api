/*
 * Servicio de aplicación del menú de platos de un local (CU-L2 y CRUD asociado).
 */
package com.sabore.plato;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.exception.CategoriaNotFoundException;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.PlatoNombreDuplicadoException;
import com.sabore.exception.PlatoNotFoundException;
import com.sabore.exception.PromocionNotFoundException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.categoria.Categoria;
import com.sabore.usuario.local.Local;
import com.sabore.promocion.Promocion;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.Rol;
import com.sabore.categoria.CategoriaRepository;
import com.sabore.usuario.Usuario;
import com.sabore.usuario.UsuarioRepository;
import com.sabore.usuario.local.LocalRepository;
import com.sabore.promocion.PromocionRepository;

@Service
public class PlatoService {

	private static final String IMAGEN_URL_CLIENTE_PREFIX = "/cliente/platos/";

	private final PlatoRepository platoRepository;
	private final LocalRepository localRepository;
	private final UsuarioRepository usuarioRepository;
	private final CategoriaRepository categoriaRepository;
	private final PromocionRepository promocionRepository;
	private final AlmacenamientoImagenPlatoService almacenamientoImagenPlatoService;

	public PlatoService(
			PlatoRepository platoRepository,
			LocalRepository localRepository,
			UsuarioRepository usuarioRepository,
			CategoriaRepository categoriaRepository,
			PromocionRepository promocionRepository,
			AlmacenamientoImagenPlatoService almacenamientoImagenPlatoService) {
		this.platoRepository = platoRepository;
		this.localRepository = localRepository;
		this.usuarioRepository = usuarioRepository;
		this.categoriaRepository = categoriaRepository;
		this.promocionRepository = promocionRepository;
		this.almacenamientoImagenPlatoService = almacenamientoImagenPlatoService;
	}

	/** Valida datos e imagen sin persistir (flujo alternativo del CU-L2 / POST validar). */
	@Transactional(readOnly = true)
	public void validateNewPlato(NewPlatoDTO request, MultipartFile imagen) {
		almacenamientoImagenPlatoService.validateOptionalImage(imagen);
	}

	@Transactional
	public PlatoResponse createPlato(String principalEmail, NewPlatoDTO request, MultipartFile imagen) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);
		validateNewPlato(request, imagen);

		String nombre = request.nombre().trim();
		assertNombreDisponible(local.getId(), nombre, null);

		Plato plato = new Plato(local, nombre, request.descripcion().trim(), request.precio());
		plato.setEstaDisponible(request.estaDisponible() == null || request.estaDisponible());
		plato = platoRepository.save(plato);

		plato.setCategorias(resolveCategorias(request.categoriaIds()));
		plato.setPromociones(resolvePromocionesOpcional(local.getId(), request.promocionIds()));
		plato = platoRepository.save(plato);

		if (imagen != null && !imagen.isEmpty()) {
			String ruta = almacenamientoImagenPlatoService.storeImagenPlato(local.getId(), plato.getId(), imagen);
			plato.setRutaImagen(ruta);
			plato = platoRepository.save(plato);
		}

		return reloadPlatoResponse(local.getId(), plato.getId());
	}

	@Transactional(readOnly = true)
	public PlatoResponse getPlatoByIdForOwner(String principalEmail, Long idPlato) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		Plato plato = platoRepository
				.findByIdAndLocalIdWithLocal(idPlato, local.getId())
				.orElseThrow(() -> new PlatoNotFoundException("Plato no encontrado: " + idPlato));
		return PlatoResponse.from(plato);
	}

	@Transactional(readOnly = true)
	public List<PlatoResponse> getPlatosByFilterForOwner(String principalEmail, FilterPlatoDTO filter) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		FilterPlatoDTO criteria = filter != null ? filter : new FilterPlatoDTO(null);
		List<Plato> platos;
		if (criteria.estaDisponible() != null) {
			platos = platoRepository.findByLocalIdAndEstaDisponibleOrderByNombreAsc(
					local.getId(), criteria.estaDisponible());
		}
		else {
			platos = platoRepository.findByLocalIdOrderByNombreAsc(local.getId());
		}
		return platos.stream().map(PlatoResponse::from).toList();
	}

	@Transactional
	public PlatoResponse updatePlatoForOwner(
			String principalEmail, Long idPlato, UpdatePlatoDTO request, MultipartFile imagen) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);
		almacenamientoImagenPlatoService.validateOptionalImage(imagen);

		Plato plato = platoRepository
				.findByIdAndLocalIdWithLocal(idPlato, local.getId())
				.orElseThrow(() -> new PlatoNotFoundException("Plato no encontrado: " + idPlato));

		if (request.nombre() != null && !request.nombre().isBlank()) {
			String nombre = request.nombre().trim();
			assertNombreDisponible(local.getId(), nombre, plato.getId());
			plato.setNombre(nombre);
		}
		if (request.descripcion() != null && !request.descripcion().isBlank()) {
			plato.setDescripcion(request.descripcion().trim());
		}
		if (request.precio() != null) {
			plato.setPrecio(request.precio());
		}
		if (request.estaDisponible() != null) {
			plato.setEstaDisponible(request.estaDisponible());
		}
		if (request.categoriaIds() != null) {
			if (request.categoriaIds().isEmpty()) {
				throw new CategoriaNotFoundException("Debe indicar al menos una categoría");
			}
			plato.setCategorias(resolveCategorias(request.categoriaIds()));
		}
		if (request.promocionIds() != null) {
			plato.setPromociones(resolvePromocionesOpcional(local.getId(), request.promocionIds()));
		}
		if (imagen != null && !imagen.isEmpty()) {
			almacenamientoImagenPlatoService.deleteImagenIfExists(plato.getRutaImagen());
			String ruta = almacenamientoImagenPlatoService.storeImagenPlato(local.getId(), plato.getId(), imagen);
			plato.setRutaImagen(ruta);
		}

		platoRepository.save(plato);
		return reloadPlatoResponse(local.getId(), plato.getId());
	}

	@Transactional
	public void deletePlatoForOwner(String principalEmail, Long idPlato) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);

		Plato plato = platoRepository
				.findByIdAndLocalId(idPlato, local.getId())
				.orElseThrow(() -> new PlatoNotFoundException("Plato no encontrado: " + idPlato));

		almacenamientoImagenPlatoService.deleteImagenIfExists(plato.getRutaImagen());
		platoRepository.delete(plato);
	}

	@Transactional(readOnly = true)
	public PathHolder getPlatoImagenPathForOwner(String principalEmail, Long idPlato) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		Plato plato = platoRepository
				.findByIdAndLocalId(idPlato, local.getId())
				.orElseThrow(() -> new PlatoNotFoundException("Plato no encontrado: " + idPlato));
		if (plato.getRutaImagen() == null || plato.getRutaImagen().isBlank()) {
			throw new PlatoNotFoundException("El plato no tiene imagen");
		}
		return new PathHolder(
				almacenamientoImagenPlatoService.readImagenPlato(plato.getRutaImagen()),
				plato.getRutaImagen());
	}

	private PlatoResponse reloadPlatoResponse(Long localId, Long platoId) {
		Plato plato = platoRepository
				.findByIdAndLocalIdWithLocal(platoId, localId)
				.orElseThrow(() -> new PlatoNotFoundException("Plato no encontrado: " + platoId));
		return PlatoResponse.from(plato);
	}

	private Set<Categoria> resolveCategorias(List<Long> ids) {
		if (ids == null || ids.isEmpty()) {
			throw new CategoriaNotFoundException("Debe seleccionar al menos una categoría");
		}
		Set<Long> uniqueIds = new HashSet<>(ids);
		if (categoriaRepository.countByIdIn(uniqueIds) != uniqueIds.size()) {
			throw new CategoriaNotFoundException("Una o más categorías no existen");
		}
		return new HashSet<>(categoriaRepository.findAllById(uniqueIds));
	}

	private Set<Promocion> resolvePromocionesOpcional(Long localId, List<Long> ids) {
		if (ids == null || ids.isEmpty()) {
			return Set.of();
		}
		Set<Long> uniqueIds = new HashSet<>(ids);
		List<Promocion> promociones = promocionRepository.findByIdInAndLocalId(uniqueIds, localId);
		if (promociones.size() != uniqueIds.size()) {
			throw new PromocionNotFoundException(
					"Una o más promociones no existen o no pertenecen a este local");
		}
		return new HashSet<>(promociones);
	}

	private void assertNombreDisponible(Long localId, String nombre, Long platoIdExcluido) {
		boolean duplicado = platoIdExcluido == null
				? platoRepository.existsByLocalIdAndNombreIgnoreCase(localId, nombre)
				: platoRepository.existsByLocalIdAndNombreIgnoreCaseAndIdNot(localId, nombre, platoIdExcluido);
		if (duplicado) {
			throw new PlatoNombreDuplicadoException("Ya existe un plato con ese nombre en el menú");
		}
	}

	@Transactional(readOnly = true)
	public Local getLocalByEmailOrDeny(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		Local local = localRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Local no encontrado: " + email));
		if (local.getRol() != Rol.LOCAL) {
			throw new AccessDeniedException("Solo un local puede acceder a este recurso");
		}
		return local;
	}

	public void assertLocalOperativo(Local local) {
		if (local.getEstaHabilitado() == EstadoLocal.BLOQUEADO) {
			throw new LocalNoHabilitadoException(
					"El local no está habilitado para realizar esta operación");
		}
	}

	public record PathHolder(Path path, String rutaRelativa) {
	}

	@Transactional(readOnly = true)
	public PlatoResponse getPlatoByIdForCliente(String principalEmail, Long idPlato) {
		assertClienteByEmail(principalEmail);
		Plato plato = resolvePlatoVisibleForCliente(idPlato);
		return PlatoResponse.from(plato, imagenUrlForCliente(plato.getId()));
	}

	@Transactional(readOnly = true)
	public PathHolder getPlatoImagenPathForCliente(String principalEmail, Long idPlato) {
		assertClienteByEmail(principalEmail);
		Plato plato = resolvePlatoVisibleForCliente(idPlato);
		if (plato.getRutaImagen() == null || plato.getRutaImagen().isBlank()) {
			throw new PlatoNotFoundException("El plato no tiene imagen");
		}
		return new PathHolder(
				almacenamientoImagenPlatoService.readImagenPlato(plato.getRutaImagen()),
				plato.getRutaImagen());
	}

	private Plato resolvePlatoVisibleForCliente(Long idPlato) {
		Plato plato = platoRepository
				.findByIdDisponibleWithLocal(idPlato)
				.orElseThrow(() -> new PlatoNotFoundException("Plato no encontrado: " + idPlato));
		if (plato.getLocal().getEstaHabilitado() != EstadoLocal.HABILITADO) {
			throw new PlatoNotFoundException("Plato no encontrado: " + idPlato);
		}
		return plato;
	}

	private void assertClienteByEmail(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		Usuario usuario = usuarioRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado: " + email));
		if (usuario.getRol() != Rol.CLIENTE) {
			throw new AccessDeniedException("Solo un cliente puede acceder a este recurso");
		}
	}

	private static String imagenUrlForCliente(Long platoId) {
		return IMAGEN_URL_CLIENTE_PREFIX + platoId + "/imagen";
	}

	// *** TODOS ***
	@Transactional(readOnly = true)
	public List<PlatoResponse> getByFilter(FilterPlatoClienteDTO filtro) {

		// Base specification: only platos disponibles
		Specification<Plato> spec =
				(root, query, cb) -> cb.isTrue(root.get("estaDisponible"));

		// Precio mínimo
		if (filtro.minPrecio() != null) {
			spec = spec.and((root, query, cb) ->
					cb.greaterThanOrEqualTo(root.get("precio"), filtro.minPrecio().floatValue()));
		}

		// Precio máximo
		if (filtro.maxCosto() != null) {
			spec = spec.and((root, query, cb) ->
					cb.lessThanOrEqualTo(root.get("precio"), filtro.maxCosto().floatValue()));
		}

		// Nombre contiene
		if (filtro.nombre() != null && !filtro.nombre().isBlank()) {
			spec = spec.and((root, query, cb) ->
					cb.like(cb.lower(root.get("nombre")),
							"%" + filtro.nombre().toLowerCase() + "%"));
		}

		// Categoría exacta
		if (filtro.categoria() != null && !filtro.categoria().isBlank()) {
			spec = spec.and((root, query, cb) ->
					cb.equal(
							cb.lower(root.join("categorias").get("nombre")),
							filtro.categoria().toLowerCase()
					));
		}

		// Orden por precio
		Sort sort = Sort.by("precio");
		if (filtro.ordenPrecio() != null) {
			if (filtro.ordenPrecio().equalsIgnoreCase("desc")) {
				sort = Sort.by(Sort.Direction.DESC, "precio");
			} else {
				sort = Sort.by(Sort.Direction.ASC, "precio");
			}
		}

		// Ejecutar consulta
		List<Plato> platos = platoRepository.findAll(spec, sort);

		// Mapear a DTO de respuesta
		return platos.stream()
				.map(PlatoResponse::from)
				.toList();
	}



	// *** TODOS ***
	@Transactional(readOnly = true)
	public PlatoResponse getById(Long idPlato) {

		// Me aseguro de retornar un opcional
        Optional<Plato> platoOptional = platoRepository.findById(idPlato);

		// Me fijo si el opcional está vacio
		if(platoOptional.isEmpty()) { throw  new PlatoNotFoundException("Ese plato no existe"); }

		// Esto desempaqueta el plato de la db porque se que no esta vacio
		Plato plato = platoOptional.get();

        return PlatoResponse.from(plato);
	}


}
