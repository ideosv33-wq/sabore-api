/*
 * Controlador REST de bloqueo y desbloqueo de cuentas cliente/local por el administrador.
 */
package com.sabore.usuario.administrador;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/administradores/usuarios")
@Tag(
		name = "Administrador",
		description = "Endpoints bajo /administradores/** (rol ADMINISTRADOR)")
public class UsuarioAdministradorController {

	private final UsuarioAdministradorService usuarioAdministradorService;

	public UsuarioAdministradorController(UsuarioAdministradorService usuarioAdministradorService) {
		this.usuarioAdministradorService = usuarioAdministradorService;
	}

	@PutMapping("/{id}/bloquear")
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Bloquear cuenta",
			description = "Marca la cuenta como BLOQUEADO (idempotente). Rechaza administradores. "
					+ "Impide login y corta JWT activos en la siguiente petición. Requiere JWT de administrador.")
	public UsuarioAdministradorItemResponse bloquearUsuario(
			@PathVariable("id") Long id,
			@RequestParam(defaultValue = "true") boolean incluirFoto,
			Authentication authentication) {
		return usuarioAdministradorService.bloquearUsuarioForAdministrador(
				authentication.getName(), id, incluirFoto);
	}

	@PutMapping("/{id}/desbloquear")
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Desbloquear cuenta",
			description = "Marca la cuenta como HABILITADO (idempotente). Rechaza administradores. "
					+ "Requiere JWT de administrador.")
	public UsuarioAdministradorItemResponse desbloquearUsuario(
			@PathVariable("id") Long id,
			@RequestParam(defaultValue = "true") boolean incluirFoto,
			Authentication authentication) {
		return usuarioAdministradorService.desbloquearUsuarioForAdministrador(
				authentication.getName(), id, incluirFoto);
	}
}
