/*
 * Controlador REST del administrador (ruta base /administradores).
 * Sin registro público; contraseña editable solo por el propio administrador autenticado.
 */
package com.sabore.usuarios.administradores;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.usuarios.administradores.dto.AdministradorResponse;
import com.sabore.usuarios.administradores.dto.UpdateAdministradorRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/administradores")
@Tag(name = "Administradores", description = "Cuenta administrativa interna (sin alta pública)")
public class AdministradorController {

	private final AdministradorService administradorService;

	public AdministradorController(AdministradorService administradorService) {
		this.administradorService = administradorService;
	}

	@GetMapping("/yo")
	@Operation(
			summary = "Administrador actual",
			description = "Resuelve el administrador autenticado desde el subject del JWT (email).")
	public AdministradorResponse getCurrentAdministrador(Authentication authentication) {
		return AdministradorResponse.from(administradorService.getAdministradorByEmail(authentication.getName()));
	}

	@PutMapping("/yo")
	@Operation(
			summary = "Actualizar contraseña",
			description = "Solo el administrador autenticado. La nueva contraseña debe cumplir las reglas de seguridad.")
	public AdministradorResponse updateAdministradorPassword(
			@Valid @RequestBody UpdateAdministradorRequest request, Authentication authentication) {
		return AdministradorResponse.from(
				administradorService.updateAdministradorPassword(authentication.getName(), request.password()));
	}
}
