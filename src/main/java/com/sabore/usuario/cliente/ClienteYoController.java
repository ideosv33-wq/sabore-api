/*
 * Controlador REST del cliente autenticado: perfil bajo /clientes/yo.
 */
package com.sabore.usuario.cliente;

import com.sabore.usuario.RecuperarContrasenaDTO;
import jakarta.mail.MessagingException;
import jakarta.validation.constraints.Email;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;
import com.sabore.usuario.ConfigUsuarioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/clientes/yo")
@Tag(name = "Cliente", description = "Endpoints bajo /clientes/** (rol CLIENTE)")
public class ClienteYoController {

	private final ConfigUsuarioService configUsuarioService;

	public ClienteYoController(ConfigUsuarioService configUsuarioService) {
		this.configUsuarioService = configUsuarioService;
	}

	@GetMapping
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(
			summary = "Perfil del cliente",
			description = "Devuelve los datos del cliente autenticado, incluido el saldo de cupón disponible.")
	public ClienteResponse getProfile(Authentication authentication) {
		return configUsuarioService.getClienteProfileForOwner(authentication.getName());
	}

	@PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(
			summary = "Actualizar perfil del cliente",
			description = "Actualización parcial del perfil autenticado. Parts: datos (JSON con campos opcionales) "
					+ "e imagen (avatar opcional; JPG/JPEG/PNG; máx. 10 MB). No modifica email, cupón ni verificación.")
	public ClienteResponse updateProfile(
			Authentication authentication,
			@io.swagger.v3.oas.annotations.Parameter(
					content = @io.swagger.v3.oas.annotations.media.Content(
							mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @io.swagger.v3.oas.annotations.media.Schema(
									implementation = UpdateClienteRequest.class)))
			@Valid
			@RequestPart("datos")
			UpdateClienteRequest request,
			@io.swagger.v3.oas.annotations.Parameter(
					description = "Archivo de imagen opcional",
					content = @io.swagger.v3.oas.annotations.media.Content(
							mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
							schema = @io.swagger.v3.oas.annotations.media.Schema(
									type = "string",
									format = "binary")))
			@RequestPart(value = "imagen", required = false)
			MultipartFile imagen) {
		return configUsuarioService.updateCliente(authentication.getName(), request, imagen);
	}

	@PatchMapping("/password")
	@AutorizadoPara(publico = true)
	@Operation(
			summary = "Cambiar contraseña",
			description = "Actualiza la contraseña utilizando un código de verificación válido.")
	public void updatePassword(
			@Valid @RequestBody RecuperarContrasenaDTO request) {

		configUsuarioService.updatePassCliente(request);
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
