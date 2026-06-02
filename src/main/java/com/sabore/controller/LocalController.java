/*
 * Controlador REST del local autenticado: perfil y disponibilidad operativa (CU-L3).
 */
package com.sabore.controller;

import com.sabore.dto.local.FilterSimpleLocalDTO;
import com.sabore.dto.local.SimpleLocalDTO;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.dto.local.LocalResponse;
import com.sabore.model.enums.Rol;
import com.sabore.service.LocalService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

@RestController
@RequestMapping("/locales")
@Tag(name = "Local disponible o cerrado", description = "Perfil y disponibilidad operativa del local (CU-L3)")
public class LocalController {

	private final LocalService localService;

	public LocalController(LocalService localService) {
		this.localService = localService;
	}

	@GetMapping("/yo")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Perfil del local",
			description = "Devuelve los datos del local autenticado, incluido estaDisponible (disponibilidad operativa).")
	public LocalResponse getProfile(Authentication authentication) {
		return localService.getLocalProfileForOwner(authentication.getName());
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
}
