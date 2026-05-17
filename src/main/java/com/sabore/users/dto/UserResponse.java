/*
 * DTO de salida con datos públicos de un usuario (sin contraseña).
 * Se construye desde la entidad User para las respuestas REST.
 */
package com.sabore.users.dto;

import java.time.Instant;

import com.sabore.users.User;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Usuario (sin contraseña)")
public record UserResponse(
		@Schema(description = "Id interno") Long id,
		@Schema(description = "Nombre de usuario") String username,
		@Schema(description = "Fecha de creación (UTC)") Instant createdAt) {

	public static UserResponse from(User user) {
		return new UserResponse(user.getId(), user.getUsername(), user.getCreatedAt());
	}
}
