/*
 * DTO de entrada para registrar el token FCM del cliente autenticado (POST /clientes/yo/registrar-token).
 */
package com.sabore.socket;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Token de dispositivo FCM del cliente")
public record RegistrarTokenFcmRequest(
		@NotBlank(message = "El token no puede estar vacío") @Schema(example = "fGx...device-token") String token) {
}
