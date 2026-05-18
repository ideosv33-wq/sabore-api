/*
 * Controlador REST de solicitudes de alta de locales (/locales/solicitudes).
 */
package com.sabore.solicitudes;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.solicitudes.enums.EstadoSolicitud;
import com.sabore.solicitudes.dto.CreateSolicitudLocalRequest;
import com.sabore.solicitudes.dto.ReviewSolicitudRequest;
import com.sabore.solicitudes.dto.SolicitudResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/locales/solicitudes")
@Tag(name = "Solicitudes de local", description = "Alta pública y revisión por administrador")
public class SolicitudLocalController {

	private final SolicitudLocalService solicitudLocalService;

	public SolicitudLocalController(SolicitudLocalService solicitudLocalService) {
		this.solicitudLocalService = solicitudLocalService;
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	@SecurityRequirements
	@Operation(
			summary = "Enviar solicitud de alta",
			description =
					"Público. Partes: datos (JSON) e imagenes (1-30 fotos de producto JPG/JPEG/PNG, máx. 10 MB c/u; no es avatar).")
	public SolicitudResponse submitSolicitud(
			@Valid @RequestPart("datos") CreateSolicitudLocalRequest datos,
			@RequestPart("imagenes") List<MultipartFile> imagenesProducto) {
		return SolicitudResponse.from(solicitudLocalService.submitSolicitud(datos, imagenesProducto));
	}

	@GetMapping
	@Operation(summary = "Listar solicitudes", description = "Solo administrador. Filtro por estado (default PENDIENTE).")
	public List<SolicitudResponse> listSolicitudes(
			Authentication authentication,
			@RequestParam(required = false) EstadoSolicitud estado) {
		return solicitudLocalService.listSolicitudesForAdmin(authentication.getName(), estado).stream()
				.map(SolicitudResponse::from)
				.toList();
	}

	@GetMapping("/{id}")
	@Operation(summary = "Detalle de solicitud", description = "Solo administrador.")
	public SolicitudResponse getSolicitudById(@PathVariable Long id, Authentication authentication) {
		return SolicitudResponse.from(
				solicitudLocalService.getSolicitudByIdForAdmin(authentication.getName(), id));
	}

	@PutMapping("/{id}/revision")
	@Operation(summary = "Revisar solicitud", description = "Solo administrador. APROBADO habilita el local.")
	public SolicitudResponse reviewSolicitud(
			@PathVariable Long id,
			@Valid @RequestBody ReviewSolicitudRequest request,
			Authentication authentication) {
		return SolicitudResponse.from(
				solicitudLocalService.reviewSolicitud(authentication.getName(), id, request));
	}
}
