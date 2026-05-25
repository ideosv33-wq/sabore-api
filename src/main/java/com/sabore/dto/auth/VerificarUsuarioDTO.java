/*
 * Resumen de promoción embebido en la respuesta de un plato.
 */
package com.sabore.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Codigo para activar tu cuenta.")
public record VerificarUsuarioDTO(
        @Schema(example = "maria@example.com") @NotBlank @Email String email,
        @Schema(example = "123456") @NotBlank String codigo) {

}