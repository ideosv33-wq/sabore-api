package com.sabore.api.v1.auth;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Token de acceso JWT")
public record LoginResponse(
		@Schema(description = "Valor del token Bearer") String accessToken,
		@Schema(description = "Siempre Bearer en esta API", example = "Bearer") String tokenType,
		@Schema(description = "Tiempo hasta la caducidad en milisegundos") long expiresIn) {
}
