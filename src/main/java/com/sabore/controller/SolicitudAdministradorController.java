/*
 * Controlador REST de gestión de solicitudes de habilitación por el administrador (/locales/solicitudes).
 */
package com.sabore.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.dto.solicitud.SolicitudDetalleResponse;
import com.sabore.dto.solicitud.SolicitudResumenResponse;
import com.sabore.model.enums.EstadoSolicitud;
import com.sabore.model.enums.Rol;
import com.sabore.service.SolicitudLocalService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/locales/solicitudes")
@Tag(
		name = "Solicitudes de local (administrador)",
		description = "Listado y detalle de solicitudes de habilitación; aprobación y rechazo (rol ADMINISTRADOR)")
public class SolicitudAdministradorController {

	private final SolicitudLocalService solicitudLocalService;

	public SolicitudAdministradorController(SolicitudLocalService solicitudLocalService) {
		this.solicitudLocalService = solicitudLocalService;
	}

	@GetMapping
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Listar solicitudes",
			description = "Devuelve solicitudes de habilitación filtradas por estado (por defecto PENDIENTE). "
					+ "Requiere JWT de administrador.")
	public List<SolicitudResumenResponse> listSolicitudes(
			@RequestParam(name = "estado", required = false, defaultValue = "PENDIENTE") EstadoSolicitud estado,
			Authentication authentication) {
		return solicitudLocalService.listSolicitudesForAdministrador(authentication.getName(), estado);
	}

	@GetMapping("/{id}")
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Detalle de solicitud",
			description = "Datos del local y de la solicitud para revisión administrativa. "
					+ "Requiere JWT de administrador.")
	public SolicitudDetalleResponse getSolicitudById(
			@PathVariable("id") Long id, Authentication authentication) {
		return solicitudLocalService.getSolicitudByIdForAdministrador(authentication.getName(), id);
	}

	@PutMapping("/{id}/aprobar")
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Aprobar solicitud",
			description = "Marca la solicitud como APROBADO y habilita el local (EstadoLocal=HABILITADO). "
					+ "Requiere JWT de administrador y solicitud en estado PENDIENTE.")
	public SolicitudDetalleResponse approveSolicitud(
			@PathVariable("id") Long id, Authentication authentication) {
		return solicitudLocalService.approveSolicitudForAdministrador(authentication.getName(), id);
	}

	@PutMapping("/{id}/rechazar")
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Rechazar solicitud",
			description = "Marca la solicitud como RECHAZADO. El local permanece BLOQUEADO. "
					+ "Requiere JWT de administrador y solicitud en estado PENDIENTE.")
	public SolicitudDetalleResponse refuseSolicitud(
			@PathVariable("id") Long id, Authentication authentication) {
		return solicitudLocalService.refuseSolicitudForAdministrador(authentication.getName(), id);
	}
}
