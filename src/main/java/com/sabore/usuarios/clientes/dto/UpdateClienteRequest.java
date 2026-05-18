/*
 * DTO de entrada para actualizar el cliente autenticado (PUT /clientes/yo); campos opcionales.
 */
package com.sabore.usuarios.clientes.dto;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.usuarios.validations.NombreAlfabetico;
import com.sabore.usuarios.validations.PasswordSegura;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;

@Schema(description = "Actualización parcial de cliente")
public record UpdateClienteRequest(
		@PasswordSegura @Schema(example = "NuevaPass2#") String password,
		@NombreAlfabetico @Schema(example = "María") String nombre,
		@NombreAlfabetico @Schema(example = "García") String apellido,
		@Valid DireccionRequest direccion,
		@Schema(example = "15/05/1990") @JsonFormat(pattern = "dd/MM/yyyy") LocalDate fechaNacimiento) {
}
