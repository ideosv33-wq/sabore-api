/*
 * Avatar de cuenta (Usuario.ruta_foto): una imagen de perfil por usuario, distinta de imágenes de producto en solicitudes.
 */
package com.sabore.service;

import org.springframework.stereotype.Service;

import com.sabore.util.ImagenArchivoSupport;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AlmacenamientoAvatarUsuarioService {

	private final ImagenArchivoSupport imagenArchivoSupport;

	public AlmacenamientoAvatarUsuarioService(ImagenArchivoSupport imagenArchivoSupport) {
		this.imagenArchivoSupport = imagenArchivoSupport;
	}

	public String storeAvatar(String carpetaRol, Long usuarioId, MultipartFile file) {
		String extension = ImagenArchivoSupport.resolveExtension(file);
		String relativePath = "avatars/" + carpetaRol + "/" + usuarioId + "." + extension;
		return imagenArchivoSupport.saveImage(file, relativePath);
	}

	public String storeAvatarCliente(Long clienteId, MultipartFile file) {
		return storeAvatar("clientes", clienteId, file);
	}

	public String storeAvatarLocal(Long localId, MultipartFile file) {
		return storeAvatar("locales", localId, file);
	}

	public String storeAvatarAdministrador(Long administradorId, MultipartFile file) {
		return storeAvatar("administradores", administradorId, file);
	}

	public void deleteAvatarIfExists(String relativePath) {
		imagenArchivoSupport.deleteIfExists(relativePath);
	}

	public java.nio.file.Path resolvePath(String relativePath) {
		return imagenArchivoSupport.resolvePath(relativePath);
	}
}
