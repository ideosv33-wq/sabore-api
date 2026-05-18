/*
 * DTO para actualizar la contraseña del administrador autenticado.
 */
package com.sabore.usuarios.administradores.dto;

import com.sabore.usuarios.validations.PasswordSegura;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Nueva contraseña del administrador")
public record UpdateAdministradorRequest(
		@NotBlank @PasswordSegura @Schema(example = "Secret1!") String password) {
}
