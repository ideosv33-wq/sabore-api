package com.sabore.api.v1.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Credenciales para emitir JWT")
public record LoginRequest(
		@Schema(example = "alice") @NotBlank String username,
		@Schema(example = "secretpass") @NotBlank String password) {
}
