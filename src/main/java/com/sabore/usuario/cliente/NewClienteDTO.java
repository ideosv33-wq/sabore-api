/*
 * DTO de entrada para el registro de un cliente (POST /clientes).
 */
package com.sabore.usuario.cliente;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.usuario.DireccionRequest;
import com.sabore.validation.CiUruguaya;
import com.sabore.validation.NombreAlfabetico;
import com.sabore.validation.PasswordSegura;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Registro de cliente")
public record NewClienteDTO(
		@NotBlank @Email @Schema(example = "maria@example.com") String email,
		@NotBlank @PasswordSegura @Schema(example = "Secret1!") String password,
		@NotBlank @NombreAlfabetico @Schema(example = "María") String nombre,
		@NotBlank @NombreAlfabetico @Schema(example = "García") String apellido,
		@NotNull @CiUruguaya @Schema(example = "12345678") Long ci,
		@NotNull @Valid DireccionRequest direccion,
		@NotNull
				@Schema(example = "15/05/1990")
				@JsonFormat(pattern = "dd/MM/yyyy")
				LocalDate fechaNacimiento) {
}
