/*
 * Controlador REST del catálogo de platos para el cliente (listado, detalle e imagen).
 */
package com.sabore.plato;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;

import com.sabore.enums.PlatoOrdenamiento;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;
import com.sabore.exception.ImagenInvalidaException;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/cliente")
@Tag(name = "Platos del cliente", description = "Catálogo de platos para el cliente autenticado")
public class PlatoClienteController {

	private final PlatoService platoService;

	public PlatoClienteController(PlatoService platoService) {
		this.platoService = platoService;
	}

	@GetMapping("/platos")
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(
			summary = "Listar platos por filtro",
			description = "Lista platos disponibles de locales habilitados y operativamente disponibles; filtros opcionales por precio, categoría y nombre.")
	public ResponseEntity<Page<PlatoResponse>> getByFilter(
			@AuthenticationPrincipal String email,
			@RequestParam(required = false, defaultValue = "") String nombre,
			@RequestParam(required = false) List<Long> idCategorias,
			@RequestParam(required = false) Float minPrecio,
			@RequestParam(required = false) Float maxPrecio,
			@RequestParam(defaultValue = "NOMBRE_ASC") PlatoOrdenamiento ordenamiento,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {

		FilterPlatoClienteDTO filtro = new FilterPlatoClienteDTO();
		filtro.setNombre(nombre);
		filtro.setIdCategorias(idCategorias);
		filtro.setMinPrecio(minPrecio);
		filtro.setMaxPrecio(maxPrecio);
		filtro.setOrdenamiento(ordenamiento);

		Pageable pageable = PageRequest.of(page, size);
		return ResponseEntity.ok(platoService.getPlatosForCliente(email, filtro, pageable));
	}

	@PostMapping("/plato")
	@AutorizadoPara(publico = true)
	@Operation(summary = "Detalle de plato (legacy)", description = "Detalle por id sin autenticación de cliente (endpoint legacy).")
	public PlatoResponse getPlato(Long idPlato) {
		return platoService.getById(idPlato);
	}

	@GetMapping("/platos/{id}")
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(
			summary = "Detalle de plato",
			description = "Obtiene un plato disponible de un local habilitado y operativamente disponible. Requiere JWT de cliente.")
	public PlatoResponse getPlatoById(@PathVariable("id") Long id, Authentication authentication) {
		return platoService.getPlatoByIdForCliente(authentication.getName(), id);
	}

	@GetMapping("/platos/{id}/imagen")
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(
			summary = "Imagen del plato",
			description = "Descarga la imagen del plato si existe. Requiere JWT de cliente.")
	public ResponseEntity<Resource> getPlatoImagen(@PathVariable("id") Long id, Authentication authentication)
			throws IOException {
		var holder = platoService.getPlatoImagenPathForCliente(authentication.getName(), id);
		Resource resource = new UrlResource(holder.path().toUri());
		if (!resource.exists() || !resource.isReadable()) {
			throw new ImagenInvalidaException("Imagen no encontrada");
		}
		String contentType = Files.probeContentType(holder.path());
		if (contentType == null) {
			contentType = guessContentType(holder.rutaRelativa());
		}
		return ResponseEntity.ok().contentType(MediaType.parseMediaType(contentType)).body(resource);
	}

	private static String guessContentType(String rutaRelativa) {
		String lower = rutaRelativa.toLowerCase(Locale.ROOT);
		if (lower.endsWith(".png")) {
			return "image/png";
		}
		return "image/jpeg";
	}
}
