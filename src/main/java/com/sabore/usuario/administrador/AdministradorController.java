/*
 * Controlador REST del administrador autenticado: cambio de contraseña bajo /administradores/yo.
 */
package com.sabore.usuario.administrador;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;
import com.sabore.auth.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/administradores/yo")
@Tag(name = "Administrador", description = "Endpoints bajo /administradores/** (rol ADMINISTRADOR)")
public class AdministradorController {

	private final AuthService authService;

	public AdministradorController(AuthService authService) {
		this.authService = authService;
	}

	@PutMapping
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Cambiar contraseña",
			description = "Actualiza la contraseña del administrador autenticado y desactiva debeCambiarContrasena.")
	public AdministradorResponse changePassword(
			Authentication authentication, @Valid @RequestBody UpdateAdministradorRequest request) {
		return authService.changeAdministradorPassword(authentication.getName(), request.password());
	}
}
