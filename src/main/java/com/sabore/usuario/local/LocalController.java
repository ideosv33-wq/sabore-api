/*
 * Controlador REST del local autenticado: perfil y disponibilidad operativa (CU-L3).
 */
package com.sabore.usuario.local;

import com.sabore.usuario.ConfigUsuarioService;
import com.sabore.usuario.RecuperarContrasenaDTO;
import jakarta.mail.MessagingException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;
import com.sabore.solicitud.EstadoSolicitudLocalResponse;
import com.sabore.solicitud.SolicitudLocalService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/locales")
@Tag(name = "Local disponible o cerrado", description = "Perfil y disponibilidad operativa del local (CU-L3)")
public class LocalController {

	private final LocalService localService;
	private final SolicitudLocalService solicitudLocalService;
	private final ConfigUsuarioService configUsuarioService;

	public LocalController(LocalService localService, SolicitudLocalService solicitudLocalService,
						   ConfigUsuarioService configUsuarioService) {
		this.localService = localService;
		this.solicitudLocalService = solicitudLocalService;
		this.configUsuarioService = configUsuarioService;
	}

	@GetMapping("/yo")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Perfil del local",
			description = "Devuelve los datos del local autenticado, incluido estaDisponible (disponibilidad operativa).")
	public LocalResponse getProfile(Authentication authentication) {
		return localService.getLocalProfileForOwner(authentication.getName());
	}

	@GetMapping("/yo/solicitud")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Estado de solicitud de habilitación",
			description = "Devuelve el estado de la solicitud del local autenticado. "
					+ "Único endpoint operativo mientras estaHabilitado=BLOQUEADO.")
	public EstadoSolicitudLocalResponse getEstadoSolicitud(Authentication authentication) {
		return solicitudLocalService.getEstadoSolicitudForOwner(authentication.getName());
	}

	@PutMapping("/yo/disponibilidad/activar")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Activar disponibilidad",
			description =
					"Marca el local como DISPONIBLE para recibir pedidos. Requiere local habilitado. Idempotente si ya estaba disponible.")
	public LocalResponse activateAvailability(Authentication authentication) {
		return localService.activateAvailabilityForOwner(authentication.getName());
	}

	@PutMapping("/yo/disponibilidad/cerrar")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Cerrar disponibilidad",
			description =
					"Marca el local como NO_DISPONIBLE. Requiere local habilitado. Idempotente si ya estaba cerrado.")
	public LocalResponse deactivateAvailability(Authentication authentication) {
		return localService.deactivateAvailabilityForOwner(authentication.getName());
	}

	@PutMapping(value = "/locales/yo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Actualizar perfil del local",
			description = "Actualización parcial del local autenticado. Parts: datos (JSON con campos opcionales) "
					+ "e imagen (avatar opcional; JPG/JPEG/PNG; máx. 10 MB). No modifica email ni datos de negocio.")

	public LocalResponse updateLocal(
			Authentication authentication,
			@io.swagger.v3.oas.annotations.Parameter(
					content = @io.swagger.v3.oas.annotations.media.Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @io.swagger.v3.oas.annotations.media.Schema(
									implementation = UpdateLocalRequest.class)))

			@Valid
			@RequestPart("datos")
			UpdateLocalRequest request,
			@io.swagger.v3.oas.annotations.Parameter(
					description = "Archivo de imagen opcional",
					content = @io.swagger.v3.oas.annotations.media.Content(
							mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
							schema = @io.swagger.v3.oas.annotations.media.Schema(
									type = "string",
									format = "binary")))
			@RequestPart(value = "imagen", required = false)
			MultipartFile imagen) {
		return configUsuarioService.updateLocal(authentication.getName(), request, imagen);
	}

	@PatchMapping("/password")
	@AutorizadoPara(publico = true)
	@Operation(
			summary = "Cambiar contraseña",
			description = "Actualiza la contraseña utilizando un código de verificación válido.")
	public void updatePassword(
			@Valid @RequestBody RecuperarContrasenaDTO request) {

		configUsuarioService.updatePassLocal(request);
	}

	@PatchMapping("/password/recovery")
	@AutorizadoPara(publico = true)
	@Operation(
			summary = "Enviar código de recuperación",
			description = "Envía un código de recuperación de contraseña al correo electrónico del usuario.")
	public void recoverPassword(
			@RequestParam @Email String email) throws MessagingException {

		configUsuarioService.recoverPass(email);
	}

}
