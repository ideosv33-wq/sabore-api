/*
 * DTO de entrada para aprobar o rechazar una solicitud de local.
 */
package com.sabore.dto.solicitud;

import com.sabore.model.enums.EstadoSolicitud;
import com.sabore.validation.EstadoRevisionSolicitud;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Revisión de solicitud por administrador")
public record ReviewSolicitudRequest(
		@NotNull
				@EstadoRevisionSolicitud
				@Schema(example = "APROBADO", description = "APROBADO o RECHAZADO")
				EstadoSolicitud estado) {
}
