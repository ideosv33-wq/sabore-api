/*
 * Imágenes de producto adjuntas a una solicitud de alta de local (no son avatar de usuario).
 */
package com.sabore.solicitudes.media;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.solicitudes.errors.ImagenesSolicitudInvalidaException;
import com.sabore.usuarios.media.ImagenArchivoSupport;

@Service
public class AlmacenamientoImagenesProductoSolicitudService {

	public static final int MAX_IMAGENES_PRODUCTO = 30;

	private final ImagenArchivoSupport imagenArchivoSupport;

	public AlmacenamientoImagenesProductoSolicitudService(ImagenArchivoSupport imagenArchivoSupport) {
		this.imagenArchivoSupport = imagenArchivoSupport;
	}

	public List<String> storeImagenesProducto(Long solicitudId, List<MultipartFile> files) {
		if (files == null || files.isEmpty()) {
			throw new ImagenesSolicitudInvalidaException("Debe adjuntar al menos una imagen de producto");
		}
		if (files.size() > MAX_IMAGENES_PRODUCTO) {
			throw new ImagenesSolicitudInvalidaException(
					"No se permiten más de " + MAX_IMAGENES_PRODUCTO + " imágenes de producto");
		}
		List<String> paths = new ArrayList<>(files.size());
		int orden = 0;
		for (MultipartFile file : files) {
			String extension = ImagenArchivoSupport.resolveExtension(file);
			String relativePath =
					"locales/solicitudes/" + solicitudId + "/productos/" + orden + "." + extension;
			imagenArchivoSupport.saveImage(file, relativePath);
			paths.add(relativePath);
			orden++;
		}
		return paths;
	}

	public Path readImagenProducto(String relativePath) {
		return imagenArchivoSupport.readImage(relativePath);
	}
}
