/*
 * Controlador REST del local autenticado: perfil y disponibilidad operativa (CU-L3).
 */
package com.sabore.usuario.local;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;
import com.sabore.solicitud.EstadoSolicitudLocalResponse;
import com.sabore.solicitud.SolicitudLocalService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/locales")
@Tag(name = "Local disponible o cerrado", description = "Perfil y disponibilidad operativa del local (CU-L3)")
public class LocalController {

	private final LocalService localService;
	private final SolicitudLocalService solicitudLocalService;

	public LocalController(LocalService localService, SolicitudLocalService solicitudLocalService) {
		this.localService = localService;
		this.solicitudLocalService = solicitudLocalService;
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
}
