/*
 * Sirve la foto de perfil de un cliente desde el almacenamiento local (GET /media/fotos/{id}).
 */
package com.sabore.usuarios.clientes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.usuarios.errors.UsuarioNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/media/fotos")
@Tag(name = "Media", description = "Archivos multimedia de clientes")
public class FotoClienteController {

	private final ClienteRepository clienteRepository;
	private final ImageStorageService imageStorageService;

	public FotoClienteController(ClienteRepository clienteRepository, ImageStorageService imageStorageService) {
		this.clienteRepository = clienteRepository;
		this.imageStorageService = imageStorageService;
	}

	@GetMapping("/{id}")
	@Operation(summary = "Foto de perfil", description = "Solo el propietario del cliente puede descargar su foto.")
	public ResponseEntity<Resource> getFoto(@PathVariable Long id, Authentication authentication) throws IOException {
		Cliente cliente = clienteRepository
				.findById(id)
				.orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado: id=" + id));
		if (!cliente.getEmail().equalsIgnoreCase(authentication.getName().trim())) {
			throw new AccessDeniedException("Solo puedes acceder a tu propia foto de perfil");
		}
		String fotoPath = cliente.getFotoPath();
		if (fotoPath == null || fotoPath.isBlank()) {
			return ResponseEntity.notFound().build();
		}
		Path file = imageStorageService.resolvePath(fotoPath);
		if (!Files.exists(file)) {
			return ResponseEntity.notFound().build();
		}
		Resource resource = new UrlResource(file.toUri());
		String contentType = Files.probeContentType(file);
		if (contentType == null) {
			contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
		}
		return ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"foto\"")
				.contentType(MediaType.parseMediaType(contentType))
				.body(resource);
	}
}
