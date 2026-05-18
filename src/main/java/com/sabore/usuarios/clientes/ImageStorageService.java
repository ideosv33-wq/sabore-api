/*
 * Guarda y elimina imágenes de perfil en el directorio configurado (volumen Docker).
 */
package com.sabore.usuarios.clientes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.config.StorageProperties;
import com.sabore.usuarios.errors.ImagenInvalidaException;

@Service
public class ImageStorageService {

	private static final long MAX_BYTES = 10L * 1024 * 1024;
	private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png");
	private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png");

	private final StorageProperties storageProperties;

	public ImageStorageService(StorageProperties storageProperties) {
		this.storageProperties = storageProperties;
	}

	public String storeClienteFoto(Long clienteId, MultipartFile file) {
		validateImage(file);
		String extension = resolveExtension(file);
		String relativePath = "clientes/" + clienteId + "/foto." + extension;
		Path target = resolvePath(relativePath);
		try {
			Files.createDirectories(target.getParent());
			file.transferTo(target);
		}
		catch (IOException e) {
			throw new ImagenInvalidaException("No se pudo guardar la imagen: " + e.getMessage());
		}
		return relativePath;
	}

	public void deleteIfExists(String relativePath) {
		if (relativePath == null || relativePath.isBlank()) {
			return;
		}
		try {
			Files.deleteIfExists(resolvePath(relativePath));
		}
		catch (IOException ignored) {
			// best effort
		}
	}

	public Path resolvePath(String relativePath) {
		return Path.of(storageProperties.getImagesDirectory()).resolve(relativePath).normalize();
	}

	private void validateImage(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new ImagenInvalidaException("La imagen es obligatoria");
		}
		if (file.getSize() > MAX_BYTES) {
			throw new ImagenInvalidaException("La imagen no puede superar 10 MB");
		}
		String contentType = file.getContentType();
		if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
			throw new ImagenInvalidaException("Solo se permiten imágenes JPG, JPEG o PNG");
		}
		String extension = resolveExtension(file);
		if (!ALLOWED_EXTENSIONS.contains(extension)) {
			throw new ImagenInvalidaException("Solo se permiten imágenes JPG, JPEG o PNG");
		}
	}

	private static String resolveExtension(MultipartFile file) {
		String original = file.getOriginalFilename();
		if (original != null && original.contains(".")) {
			String ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
			if (ALLOWED_EXTENSIONS.contains(ext)) {
				return ext.equals("jpeg") ? "jpg" : ext;
			}
		}
		String contentType = file.getContentType();
		if (contentType != null) {
			if (contentType.equalsIgnoreCase("image/png")) {
				return "png";
			}
			if (contentType.equalsIgnoreCase("image/jpeg")) {
				return "jpg";
			}
		}
		throw new ImagenInvalidaException("No se pudo determinar el formato de la imagen");
	}
}
