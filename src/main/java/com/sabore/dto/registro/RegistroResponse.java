package com.sabore.dto.registro; // <--- CAMBIADO DE auth A registro

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Respuesta de registro exitoso con token")
public record RegistroResponse(
        @Schema(description = "mensaje de retorno") String mensaje
        ){
}