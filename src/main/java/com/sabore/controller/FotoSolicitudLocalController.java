/*
 * Descarga de imágenes de producto de una solicitud para revisión del administrador.
 */
package com.sabore.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.exception.ImagenInvalidaException;
import com.sabore.model.enums.Rol;
import com.sabore.service.SolicitudLocalService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/locales/solicitudes/{solicitudId}/imagenes")
@Tag(
		name = "Imágenes de solicitud (administrador)",
		description = "Descarga de fotos de producto adjuntas a la solicitud (rol ADMINISTRADOR)")
public class FotoSolicitudLocalController {

	private final SolicitudLocalService solicitudLocalService;

	public FotoSolicitudLocalController(SolicitudLocalService solicitudLocalService) {
		this.solicitudLocalService = solicitudLocalService;
	}

	@GetMapping("/{orden}")
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Descargar imagen de solicitud",
			description = "Devuelve la imagen de producto en el orden indicado (0-based). Requiere JWT de administrador.")
	public ResponseEntity<Resource> getSolicitudImagen(
			@PathVariable("solicitudId") Long solicitudId,
			@PathVariable("orden") int orden,
			Authentication authentication)
			throws IOException {
		var holder = solicitudLocalService.getSolicitudImagenPathForAdministrador(
				authentication.getName(), solicitudId, orden);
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
