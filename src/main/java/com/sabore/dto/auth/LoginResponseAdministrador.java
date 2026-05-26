/*
 * DTO de salida del login de administrador con accessToken, tipo Bearer, expiración y perfil público.
 */
package com.sabore.dto.auth;

import com.sabore.dto.administrador.AdministradorResponse;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Respuesta de inicio de sesión exitosa del administrador con token y perfil")
public record LoginResponseAdministrador(
		@Schema(description = "Valor del token Bearer") String accessToken,
		@Schema(description = "Siempre Bearer en esta API", example = "Bearer") String tokenType,
		@Schema(description = "Tiempo hasta la caducidad en milisegundos") long expiresIn,
		@Schema(description = "Datos públicos del administrador autenticado") AdministradorResponse usuario) {
}
