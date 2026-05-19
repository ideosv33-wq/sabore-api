/*
 * DTO de entrada para actualizar el local autenticado (PUT /locales/yo).
 */
package com.sabore.dto.local;

import java.util.List;

import com.sabore.dto.cliente.DireccionRequest;
import com.sabore.model.enums.MetodoPago;
import com.sabore.validation.ListaMetodosPago;
import com.sabore.validation.PasswordSegura;
import com.sabore.validation.SoloDigitos;
import com.sabore.validation.TextoAlfanumerico;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;

@Schema(description = "Actualización parcial del local autenticado")
public record UpdateLocalRequest(
		@PasswordSegura @Schema(example = "NuevaPass2#") String password,
		@TextoAlfanumerico(min = 3, max = 20) @Schema(example = "Pizzeria Roma") String nombre,
		@Valid DireccionRequest direccion,
		@TextoAlfanumerico(min = 3, max = 20) @Schema(example = "BROU") String nombreBanco,
		@SoloDigitos(min = 6, max = 20) @Schema(example = "1234567890") String cuentaBancaria,
		@ListaMetodosPago @Schema(example = "[\"EFECTIVO\"]") List<MetodoPago> metodosDePago,
		@Min(0) @Schema(example = "5") Integer rangoKM,
		@Min(0) @Schema(example = "25.5") Float precioKM) {
}
