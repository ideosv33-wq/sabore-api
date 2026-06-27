/*
 * Resumen de promoción embebido en la respuesta de un plato.
 */
package com.sabore.usuario;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Codigo para activar tu cuenta.")
public record RecuperarContrasenaDTO(
        @Schema(example = "maria@example.com") @NotBlank @Email String email,
        @Schema(example = "123456") @NotBlank String codigo,
        @Schema(example = "Secret1!") @NotBlank String password
) {

}