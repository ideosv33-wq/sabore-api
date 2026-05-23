/*
 * DTO de entrada para registrar una solicitud de alta de local (CU-S1 Crear solicitud).
 */
package com.sabore.dto.solicitud;

import java.util.List;

import com.sabore.validation.TextoAlfanumerico;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos para alta de solicitud de local")
public record NewSolicitudDTO(
        @NotBlank(message = "Debe ingresar una descripción gastronómica.")
        @Size(max = 500, message = "La descripción supera el límite de 500 caracteres.")
        @Schema(example = "Ofrecemos pizzas artesanales con ingredientes frescos y locales.")
        String descripcion
) {
}
