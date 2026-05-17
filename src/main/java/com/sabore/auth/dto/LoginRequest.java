/*
 * DTO de entrada para iniciar sesión (POST /api/v1/auth/login).
 * Contiene username y contraseña en claro para verificación.
 */
package com.sabore.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Credenciales para emitir JWT")
public record LoginRequest(
		@Schema(example = "alice") @NotBlank String username,
		@Schema(example = "secretpass") @NotBlank String password) {
}
