/*
 * Imágenes de platos del menú de un local (no son avatar ni fotos de solicitud).
 */
package com.sabore.service;

import java.nio.file.Path;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.util.ImagenArchivoSupport;

@Service
public class AlmacenamientoImagenPlatoService {

	private final ImagenArchivoSupport imagenArchivoSupport;

	public AlmacenamientoImagenPlatoService(ImagenArchivoSupport imagenArchivoSupport) {
		this.imagenArchivoSupport = imagenArchivoSupport;
	}

	public void validateOptionalImage(MultipartFile file) {
		imagenArchivoSupport.validateOptionalImage(file);
	}

	public String storeImagenPlato(Long localId, Long platoId, MultipartFile file) {
		String extension = ImagenArchivoSupport.resolveExtension(file);
		String relativePath = "locales/" + localId + "/platos/" + platoId + "." + extension;
		return imagenArchivoSupport.saveImage(file, relativePath);
	}

	public Path readImagenPlato(String relativePath) {
		return imagenArchivoSupport.readImage(relativePath);
	}

	public void deleteImagenIfExists(String relativePath) {
		imagenArchivoSupport.deleteIfExists(relativePath);
	}
}
