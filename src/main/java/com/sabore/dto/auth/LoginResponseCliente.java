/*
 * DTO de salida del login con accessToken, tipo Bearer, tiempo de expiración en milisegundos y perfil del usuario.
 */
package com.sabore.dto.auth;

import com.sabore.dto.cliente.ClienteResponse;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Respuesta de inicio de sesión exitosa con token y perfil")
public record LoginResponseCliente(
        @Schema(description = "Valor del token Bearer") String accessToken,
        @Schema(description = "Siempre Bearer en esta API", example = "Bearer") String tokenType,
        @Schema(description = "Tiempo hasta la caducidad en milisegundos") long expiresIn,
        @Schema(description = "Datos públicos del cliente autenticado") ClienteResponse usuario) {
}