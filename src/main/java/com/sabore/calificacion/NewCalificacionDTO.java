/*
 * DTO de entrada para crear una calificacion
 */
package com.sabore.calificacion;

import com.sabore.validation.TextoAlfanumerico;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Datos de registro de local y solicitud de habilitación")
public record NewCalificacionDTO(
        @NotNull @Min(1) @Max(5) Integer puntaje,
        @TextoAlfanumerico(min = 3, max = 150) @Schema(example = "bunker | Cliente atento y respetuoso.", nullable = true) String comentario

) {
}