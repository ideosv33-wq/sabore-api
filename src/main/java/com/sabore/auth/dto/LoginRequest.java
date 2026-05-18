/*
 * DTO de entrada para iniciar sesión (POST /login).
 * Contiene email y contraseña en claro para verificación.
 */
package com.sabore.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Credenciales para emitir JWT")
public record LoginRequest(
		@Schema(example = "maria@example.com") @NotBlank @Email String email,
		@Schema(example = "Secret1!") @NotBlank String password) {
}
