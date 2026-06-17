/*
 * Utilidades compartidas: validación JPG/PNG, guardado y lectura bajo el directorio configurado.
 */
package com.sabore.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.config.StorageProperties;
import com.sabore.exception.ImagenInvalidaException;

@Component
public class ImagenArchivoSupport {

	static final long MAX_BYTES = 10L * 1024 * 1024;
	private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png");
	private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png");

	private final StorageProperties storageProperties;

	public ImagenArchivoSupport(StorageProperties storageProperties) {
		this.storageProperties = storageProperties;
	}

	/** Valida formato y tamaño solo si el archivo está presente (p. ej. imagen opcional de plato). */
	public void validateOptionalImage(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			return;
		}
		validateImageFile(file);
	}

	void validateImageFile(MultipartFile file) {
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

	public String saveImage(MultipartFile file, String relativePath) {
		validateImageFile(file);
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

	public Path readImage(String relativePath) {
		Path path = resolvePath(relativePath);
		if (!Files.isRegularFile(path)) {
			throw new ImagenInvalidaException("Imagen no encontrada");
		}
		return path;
	}

	/** Lee la imagen y devuelve un data URI listo para {@code <img src>} o {@code null} si no existe. */
	public String toDataUri(String relativePath) {
		if (relativePath == null || relativePath.isBlank()) {
			return null;
		}
		Path path = resolvePath(relativePath);
		if (!Files.isRegularFile(path)) {
			return null;
		}
		try {
			byte[] bytes = Files.readAllBytes(path);
			String contentType = Files.probeContentType(path);
			if (contentType == null) {
				contentType = relativePath.toLowerCase(Locale.ROOT).endsWith(".png") ? "image/png" : "image/jpeg";
			}
			return "data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(bytes);
		}
		catch (IOException e) {
			return null;
		}
	}

	/** Igual que {@link #toDataUri(String)} pero prueba una ruta por defecto si la principal falta. */
	public String toDataUriOrDefault(String relativePath, String defaultRelativePath) {
		String dataUri = toDataUri(relativePath);
		if (dataUri != null) {
			return dataUri;
		}
		return toDataUri(defaultRelativePath);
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

	public static String resolveExtension(MultipartFile file) {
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
