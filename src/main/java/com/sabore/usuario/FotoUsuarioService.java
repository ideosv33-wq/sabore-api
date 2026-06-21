/*
 * Servicio de descarga de avatares de usuarios (cliente y local) desde el directorio configurado.
 */
package com.sabore.usuario;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;

import com.sabore.exception.ImagenInvalidaException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.util.ImagenArchivoSupport;

@Service
public class FotoUsuarioService {

	private static final String FOTO_DEFAULT = "default.jpg";

	private final UsuarioRepository usuarioRepository;
	private final ImagenArchivoSupport imagenArchivoSupport;

	FotoUsuarioService(UsuarioRepository usuarioRepository, ImagenArchivoSupport imagenArchivoSupport) {
		this.usuarioRepository = usuarioRepository;
		this.imagenArchivoSupport = imagenArchivoSupport;
	}

	public record FotoDownload(Path path, Resource resource) {}

	public FotoDownload getFoto(Long id) throws IOException {
		if (!usuarioRepository.existsById(id)) {
			throw new UsuarioNotFoundException("Usuario no encontrado");
		}

		String fotoPath = usuarioRepository.findFotoPathById(id);
		Path path = resolveExistingFotoPath(fotoPath);
		Resource resource = new UrlResource(path.toUri());
		if (!resource.exists() || !resource.isReadable()) {
			throw new ImagenInvalidaException("Imagen no encontrada");
		}
		return new FotoDownload(path, resource);
	}

	private Path resolveExistingFotoPath(String fotoPath) {
		String relative = (fotoPath == null || fotoPath.isBlank()) ? FOTO_DEFAULT : fotoPath;
		Path path = imagenArchivoSupport.resolvePath(relative);
		if (!Files.isRegularFile(path)) {
			throw new ImagenInvalidaException("Imagen no encontrada");
		}
		return path;
	}
}
