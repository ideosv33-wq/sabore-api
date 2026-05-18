/*
 * Controlador REST del administrador (ruta base /administradores).
 * Sin registro público; cuenta autenticada bajo /administradores/yo.
 */
package com.sabore.usuarios.administradores;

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

import com.sabore.usuarios.administradores.dto.AdministradorResponse;
import com.sabore.usuarios.administradores.dto.UpdateAdministradorRequest;
import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.usuarios.enums.Rol;
import com.sabore.usuarios.media.AvatarHttpResponseFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/administradores")
@Tag(name = "Administradores", description = "Cuenta administrativa interna (/administradores/yo)")
public class AdministradorController {

	private final AdministradorService administradorService;
	private final AvatarHttpResponseFactory avatarHttpResponseFactory;

	public AdministradorController(
			AdministradorService administradorService,
			AvatarHttpResponseFactory avatarHttpResponseFactory) {
		this.administradorService = administradorService;
		this.avatarHttpResponseFactory = avatarHttpResponseFactory;
	}

	@GetMapping("/yo")
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Administrador actual",
			description = "Resuelve el administrador autenticado desde el subject del JWT (email).")
	public AdministradorResponse getCurrentAdministrador(Authentication authentication) {
		return AdministradorResponse.from(
				administradorService.getAdministradorByEmail(authentication.getName()));
	}

	@PutMapping("/yo")
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Actualizar contraseña",
			description = "Solo el administrador autenticado. La nueva contraseña debe cumplir las reglas de seguridad.")
	public AdministradorResponse updateCurrentAdministradorPassword(
			@Valid @RequestBody UpdateAdministradorRequest request, Authentication authentication) {
		return AdministradorResponse.from(administradorService.updateCurrentAdministradorPassword(
				authentication.getName(), request.password()));
	}

	@PutMapping(value = "/yo/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(summary = "Subir avatar", description = "Avatar de perfil (Usuario.ruta_foto). JPG/JPEG/PNG; máx. 10 MB.")
	public AdministradorResponse updateCurrentAdministradorFoto(
			@RequestPart("foto") MultipartFile foto, Authentication authentication) {
		return AdministradorResponse.from(
				administradorService.updateCurrentAdministradorFoto(authentication.getName(), foto));
	}

	@GetMapping("/yo/foto")
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(summary = "Descargar avatar", description = "Avatar del administrador autenticado.")
	public ResponseEntity<Resource> getCurrentAdministradorFoto(Authentication authentication) {
		String fotoPath = administradorService.getCurrentAdministradorFotoPath(authentication.getName());
		return avatarHttpResponseFactory.buildInlineResponse(fotoPath);
	}
}
