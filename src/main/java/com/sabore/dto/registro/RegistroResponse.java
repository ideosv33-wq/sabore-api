package com.sabore.dto.registro; // <--- CAMBIADO DE auth A registro

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Respuesta de registro exitoso con token")
public record RegistroResponse(
        @Schema(description = "Valor del token Bearer") String accessToken,
        @Schema(description = "Siempre Bearer en esta API", example = "Bearer") String tokenType,
        @Schema(description = "Tiempo hasta la caducidad en milisegundos") long expiresIn) {
}