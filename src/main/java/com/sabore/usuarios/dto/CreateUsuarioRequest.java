/*
 * DTO de entrada para el registro de un usuario (POST /api/v1/users).
 * Valida username y contraseña antes de pasar al servicio.
 */
package com.sabore.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Registro de usuario")
public record CreateUsuarioRequest(
		@Schema(description = "Nombre de usuario único", example = "alice") @NotBlank @Size(min = 3, max = 100) String username,
		@Schema(description = "Contraseña en claro (se guarda con hash)", example = "secretpass") @NotBlank @Size(min = 8, max = 128) String password) {
}
