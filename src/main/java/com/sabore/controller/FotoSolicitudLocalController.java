/*
 * Sirve imágenes de producto de una solicitud de local (no son avatares de usuario).
 * GET /locales/solicitudes/{id}/imagenes/{orden}
 */
package com.sabore.controller;

import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.model.Solicitud;
import com.sabore.model.SolicitudImagen;
import com.sabore.service.SolicitudLocalService;
import com.sabore.service.AlmacenamientoImagenesProductoSolicitudService;
import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.model.enums.Rol;
import com.sabore.exception.ImagenInvalidaException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/locales/solicitudes")
@Tag(name = "Media solicitudes local", description = "Imágenes de producto adjuntas al alta (no avatar)")
public class FotoSolicitudLocalController {

	private final SolicitudLocalService solicitudLocalService;
	private final AlmacenamientoImagenesProductoSolicitudService almacenamientoImagenesProductoSolicitudService;

	public FotoSolicitudLocalController(
			SolicitudLocalService solicitudLocalService,
			AlmacenamientoImagenesProductoSolicitudService almacenamientoImagenesProductoSolicitudService) {
		this.solicitudLocalService = solicitudLocalService;
		this.almacenamientoImagenesProductoSolicitudService = almacenamientoImagenesProductoSolicitudService;
	}

	@GetMapping("/{id}/imagenes/{orden}")
	@AutorizadoPara({ Rol.ADMINISTRADOR, Rol.LOCAL })
	@Operation(
			summary = "Descargar imagen de producto de la solicitud",
			description = "El local solo accede a imágenes de su propia solicitud. No es el avatar de la cuenta.")
	public ResponseEntity<Resource> getImagen(
			@PathVariable Long id,
			@PathVariable int orden,
			Authentication authentication) {
		Solicitud solicitud =
				solicitudLocalService.getSolicitudForMediaAccess(authentication.getName(), id);
		String ruta = solicitud.getImagenes().stream()
				.filter(img -> img.getOrden() == orden)
				.findFirst()
				.map(SolicitudImagen::getRutaRelativa)
				.orElseThrow(() -> new ImagenInvalidaException("Imagen no encontrada en la solicitud"));
		Path path = almacenamientoImagenesProductoSolicitudService.readImagenProducto(ruta);
		MediaType mediaType = resolveMediaType(path);
		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, "inline")
				.contentType(mediaType)
				.body(new FileSystemResource(path));
	}

	private static MediaType resolveMediaType(Path path) {
		try {
			String probed = Files.probeContentType(path);
			if (probed != null) {
				return MediaType.parseMediaType(probed);
			}
		}
		catch (Exception ignored) {
			// fallback por extensión
		}
		String name = path.getFileName().toString().toLowerCase();
		if (name.endsWith(".png")) {
			return MediaType.IMAGE_PNG;
		}
		return MediaType.IMAGE_JPEG;
	}
}
