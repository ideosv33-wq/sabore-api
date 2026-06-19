/*
 * DTO de entrada para actualizar el cliente autenticado (PUT /clientes/yo); campos opcionales.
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

@Schema(description = "Actualización parcial de cliente")
public record UpdateClienteRequest(
		@PasswordSegura @Schema(example = "NuevaPass2#") String password,
		@NombreAlfabetico @Schema(example = "María") String nombre,
		@NombreAlfabetico @Schema(example = "García") String apellido,
		@CiUruguaya @Schema(example = "12345678") Long ci,
		@Valid DireccionRequest direccion,
		@Schema(example = "15/05/1990") @JsonFormat(pattern = "dd/MM/yyyy") LocalDate fechaNacimiento) {
}
