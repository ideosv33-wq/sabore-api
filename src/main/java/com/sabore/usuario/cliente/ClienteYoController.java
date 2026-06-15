/*
 * Controlador REST del cliente autenticado: perfil bajo /clientes/yo.
 */
package com.sabore.usuario.cliente;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;
import com.sabore.usuario.ConfigUsuarioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/clientes/yo")
@Tag(name = "Cliente (perfil)", description = "Perfil del cliente autenticado")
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
}
