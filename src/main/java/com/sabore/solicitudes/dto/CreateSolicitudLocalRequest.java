/*
 * DTO de entrada para solicitud pública de alta de local (part JSON multipart).
 */
package com.sabore.solicitudes.dto;

import java.util.List;

import com.sabore.usuarios.clientes.dto.DireccionRequest;
import com.sabore.usuarios.enums.MetodoPago;
import com.sabore.usuarios.validations.ListaMetodosPago;
import com.sabore.usuarios.validations.RutDoceDigitos;
import com.sabore.usuarios.validations.SoloDigitos;
import com.sabore.usuarios.validations.TextoAlfanumerico;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Datos de solicitud de alta de local")
public record CreateSolicitudLocalRequest(
		@NotBlank @Email @Schema(example = "local@example.com") String email,
		@NotBlank @TextoAlfanumerico(min = 3, max = 20) @Schema(example = "Pizzeria Roma") String nombre,
		@NotNull @Valid DireccionRequest direccion,
		@NotBlank @TextoAlfanumerico(min = 3, max = 150) @Schema(example = "Pizzeria Roma SRL") String razonSocial,
		@NotBlank @RutDoceDigitos @Schema(example = "123456789012") String rut,
		@NotBlank @TextoAlfanumerico(min = 3, max = 20) @Schema(example = "BROU") String nombreBanco,
		@NotBlank @SoloDigitos(min = 6, max = 20) @Schema(example = "1234567890") String cuentaBancaria,
		@NotNull @ListaMetodosPago @Schema(example = "[\"EFECTIVO\",\"DEBITO\"]") List<MetodoPago> metodosDePago,
		@NotNull @Min(0) @Schema(example = "5") Integer rangoKM,
		@NotNull @Min(0) @Schema(example = "25.5") Float precioKM,
		@NotBlank @Size(max = 500) @Schema(example = "Local de pizzas en el centro") String descripcion) {
}
