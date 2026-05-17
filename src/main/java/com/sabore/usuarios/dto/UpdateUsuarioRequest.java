/*
 * DTO de entrada para actualizar un usuario (PUT /api/v1/users/{id}).
 * Campos opcionales: solo se aplican los que el cliente envía.
 */
package com.sabore.usuarios.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "Actualización parcial; omite los campos que no quieras cambiar")
public record UpdateUsuarioRequest(
		@Schema(description = "Nuevo nombre de usuario (opcional)", example = "alice2") @Size(min = 3, max = 100) String username,
		@Schema(description = "Nueva contraseña (opcional)", example = "newsecret12") @Size(min = 8, max = 128) String password) {
}
