/*
 * DTO de salida con datos públicos de un usuario (sin contraseña).
 * Se construye desde la entidad Usuario para las respuestas REST.
 */
package com.sabore.usuarios.dto;

import java.time.Instant;

import com.sabore.usuarios.Usuario;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Usuario (sin contraseña)")
public record UsuarioResponse(
		@Schema(description = "Id interno") Long id,
		@Schema(description = "Nombre de usuario") String username,
		@Schema(description = "Fecha de creación (UTC)") Instant createdAt) {

	public static UsuarioResponse from(Usuario usuario) {
		return new UsuarioResponse(usuario.getId(), usuario.getUsername(), usuario.getCreatedAt());
	}
}
