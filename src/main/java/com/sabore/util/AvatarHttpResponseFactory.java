/*
 * Construye respuestas HTTP inline para avatares almacenados en disco (uso desde /{rol}/yo/foto).
 */
package com.sabore.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import com.sabore.service.AlmacenamientoAvatarUsuarioService;

@Component
public class AvatarHttpResponseFactory {

	private final AlmacenamientoAvatarUsuarioService almacenamientoAvatarUsuarioService;

	public AvatarHttpResponseFactory(AlmacenamientoAvatarUsuarioService almacenamientoAvatarUsuarioService) {
		this.almacenamientoAvatarUsuarioService = almacenamientoAvatarUsuarioService;
	}

	public ResponseEntity<Resource> buildInlineResponse(String fotoPath) {
		if (fotoPath == null || fotoPath.isBlank()) {
			return ResponseEntity.notFound().build();
		}
		Path file = almacenamientoAvatarUsuarioService.resolvePath(fotoPath);
		if (!Files.isRegularFile(file)) {
			return ResponseEntity.notFound().build();
		}
		String contentType = probeContentType(file);
		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"avatar\"")
				.contentType(MediaType.parseMediaType(contentType))
				.body(new FileSystemResource(file));
	}

	private static String probeContentType(Path file) {
		try {
			String probed = Files.probeContentType(file);
			if (probed != null) {
				return probed;
			}
		}
		catch (IOException ignored) {
			// fallback por extensión
		}
		String name = file.getFileName().toString().toLowerCase();
		if (name.endsWith(".png")) {
			return MediaType.IMAGE_PNG_VALUE;
		}
		return MediaType.IMAGE_JPEG_VALUE;
	}
}
