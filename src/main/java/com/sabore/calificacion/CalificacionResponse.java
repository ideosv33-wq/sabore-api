package com.sabore.calificacion;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Calificacion registrada")
public record CalificacionResponse(
        @Schema(description = "mensaje de retorno") String mensaje
){
}

