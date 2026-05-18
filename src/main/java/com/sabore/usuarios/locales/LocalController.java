/*
 * Controlador REST del local autenticado (/locales/yo).
 */
package com.sabore.usuarios.locales;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.solicitudes.SolicitudLocalService;
import com.sabore.solicitudes.dto.SolicitudResponse;
import com.sabore.usuarios.locales.dto.LocalResponse;
import com.sabore.usuarios.locales.dto.UpdateLocalRequest;
import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.usuarios.enums.Rol;
import com.sabore.usuarios.media.AvatarHttpResponseFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/locales")
@Tag(name = "Locales", description = "Cuenta del local autenticado (/locales/yo)")
public class LocalController {

	private final LocalService localService;
	private final SolicitudLocalService solicitudLocalService;
	private final AvatarHttpResponseFactory avatarHttpResponseFactory;

	public LocalController(
			LocalService localService,
			SolicitudLocalService solicitudLocalService,
			AvatarHttpResponseFactory avatarHttpResponseFactory) {
		this.localService = localService;
		this.solicitudLocalService = solicitudLocalService;
		this.avatarHttpResponseFactory = avatarHttpResponseFactory;
	}

	@GetMapping("/yo")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(summary = "Local actual", description = "Perfil del local autenticado.")
	public LocalResponse getCurrentLocal(Authentication authentication) {
		return LocalResponse.from(localService.getLocalByEmailOrDeny(authentication.getName()));
	}

	@PutMapping("/yo")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Actualizar cuenta",
			description = "Requiere local habilitado operativamente. No modifica email, RUT ni razón social.")
	public LocalResponse updateCurrentLocal(
			@Valid @RequestBody UpdateLocalRequest request, Authentication authentication) {
		return LocalResponse.from(localService.updateCurrentLocal(authentication.getName(), request));
	}

	@PutMapping(value = "/yo/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Subir avatar",
			description = "Avatar de perfil (Usuario.ruta_foto). Requiere local habilitado operativamente.")
	public LocalResponse updateCurrentLocalFoto(
			@RequestPart("foto") MultipartFile foto, Authentication authentication) {
		return LocalResponse.from(localService.updateCurrentLocalFoto(authentication.getName(), foto));
	}

	@GetMapping("/yo/foto")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(summary = "Descargar avatar", description = "Permitido aunque el local esté bloqueado operativamente.")
	public ResponseEntity<Resource> getCurrentLocalFoto(Authentication authentication) {
		String fotoPath = localService.getCurrentLocalFotoPath(authentication.getName());
		return avatarHttpResponseFactory.buildInlineResponse(fotoPath);
	}

	@GetMapping("/yo/solicitud")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Estado de mi solicitud",
			description = "Permitido aunque el local esté bloqueado operativamente.")
	public SolicitudResponse getMiSolicitud(Authentication authentication) {
		return SolicitudResponse.from(
				solicitudLocalService.getSolicitudForLocalOwner(authentication.getName()));
	}
}
