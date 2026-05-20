/*
 * Controlador REST del menú de platos del local autenticado (/locales/yo/platos).
 */
package com.sabore.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.dto.plato.FilterPlatoDTO;
import com.sabore.dto.plato.NewPlatoDTO;
import com.sabore.dto.plato.PlatoResponse;
import com.sabore.dto.plato.UpdatePlatoDTO;
import com.sabore.exception.ImagenInvalidaException;
import com.sabore.model.enums.Rol;
import com.sabore.service.PlatoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/locales/yo/platos")
@Tag(name = "Platos del local", description = "Menú de platos del local autenticado (CU-L2)")
public class PlatoController {

	private final PlatoService platoService;

	public PlatoController(PlatoService platoService) {
		this.platoService = platoService;
	}

	@PostMapping(path = "/validar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Validar nuevo plato",
			description = "Valida datos e imagen sin persistir (CU-L2). Partes: datos (JSON) e imagen (opcional, JPG/JPEG/PNG, máx. 10 MB).")
	public ResponseEntity<Void> validateNewPlato(
			@Parameter(
							content =
									@Content(
											mediaType = MediaType.APPLICATION_JSON_VALUE,
											schema = @Schema(implementation = NewPlatoDTO.class)))
					@Valid
					@RequestPart("datos")
					NewPlatoDTO datos,
			@Parameter(
							content =
									@Content(
											mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
											schema = @Schema(type = "string", format = "binary")))
					@RequestPart(value = "imagen", required = false)
					MultipartFile imagen) {
		platoService.validateNewPlato(datos, imagen);
		return ResponseEntity.ok().build();
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Crear plato",
			description =
					"Registra un plato en el menú del local habilitado. Partes: datos (JSON) e imagen (opcional, JPG/JPEG/PNG, máx. 10 MB).")
	public PlatoResponse createPlato(
			@Parameter(
							content =
									@Content(
											mediaType = MediaType.APPLICATION_JSON_VALUE,
											schema = @Schema(implementation = NewPlatoDTO.class)))
					@Valid
					@RequestPart("datos")
					NewPlatoDTO datos,
			@Parameter(
							content =
									@Content(
											mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
											schema = @Schema(type = "string", format = "binary")))
					@RequestPart(value = "imagen", required = false)
					MultipartFile imagen,
			Authentication authentication) {
		return platoService.createPlato(authentication.getName(), datos, imagen);
	}

	@GetMapping
	@AutorizadoPara(Rol.LOCAL)
	@Operation(summary = "Listar platos", description = "Lista el menú del local autenticado; filtro opcional estaDisponible.")
	public List<PlatoResponse> getPlatos(
			@ModelAttribute FilterPlatoDTO filter, Authentication authentication) {
		return platoService.getPlatosByFilterForOwner(authentication.getName(), filter);
	}

	@GetMapping("/{id}")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(summary = "Detalle de plato", description = "Obtiene un plato del menú del local autenticado.")
	public PlatoResponse getPlato(@PathVariable("id") Long id, Authentication authentication) {
		return platoService.getPlatoByIdForOwner(authentication.getName(), id);
	}

	@PutMapping(path = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Actualizar plato",
			description = "Actualización parcial. Partes: datos (JSON, campos opcionales) e imagen (opcional).")
	public PlatoResponse updatePlato(
			@PathVariable("id") Long id,
			@Parameter(
							content =
									@Content(
											mediaType = MediaType.APPLICATION_JSON_VALUE,
											schema = @Schema(implementation = UpdatePlatoDTO.class)))
					@Valid
					@RequestPart("datos")
					UpdatePlatoDTO datos,
			@Parameter(
							content =
									@Content(
											mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
											schema = @Schema(type = "string", format = "binary")))
					@RequestPart(value = "imagen", required = false)
					MultipartFile imagen,
			Authentication authentication) {
		return platoService.updatePlatoForOwner(authentication.getName(), id, datos, imagen);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@AutorizadoPara(Rol.LOCAL)
	@Operation(summary = "Eliminar plato", description = "Elimina un plato del menú del local autenticado.")
	public void deletePlato(@PathVariable("id") Long id, Authentication authentication) {
		platoService.deletePlatoForOwner(authentication.getName(), id);
	}

	@GetMapping("/{id}/imagen")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(summary = "Descargar imagen del plato", description = "Devuelve la imagen almacenada del plato si existe.")
	public ResponseEntity<Resource> getPlatoImagen(
			@PathVariable("id") Long id, Authentication authentication) throws IOException {
		var holder = platoService.getPlatoImagenPathForOwner(authentication.getName(), id);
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
