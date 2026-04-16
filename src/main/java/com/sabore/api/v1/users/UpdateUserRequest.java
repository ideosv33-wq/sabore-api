package com.sabore.api.v1.users;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "Actualización parcial; omite los campos que no quieras cambiar")
public record UpdateUserRequest(
		@Schema(description = "Nuevo nombre de usuario (opcional)", example = "alice2") @Size(min = 3, max = 100) String username,
		@Schema(description = "Nueva contraseña (opcional)", example = "newsecret12") @Size(min = 8, max = 128) String password) {
}
