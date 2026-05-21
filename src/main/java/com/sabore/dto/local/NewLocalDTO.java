/*
 * DTO de entrada para crear un local
 */
package com.sabore.dto.local;

import java.util.List;

import com.sabore.dto.cliente.DireccionRequest;
import com.sabore.model.enums.MetodoPago;
import com.sabore.validation.ListaMetodosPago;
import com.sabore.validation.PasswordSegura;
import com.sabore.validation.RutDoceDigitos;
import com.sabore.validation.SoloDigitos;
import com.sabore.validation.TextoAlfanumerico;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;

@Schema(description = "Dto de un cliente local. Esta no es la solicitud")
public record NewLocalDTO(
        @TextoAlfanumerico(min = 3, max = 20) @Schema(example = "Pizzeria Roma") String nombre,
        @NotBlank @Email @Schema(example = "maria@example.com") String email,
        @PasswordSegura @Schema(example = "NuevaPass2#") String password,
        @NotNull @Valid DireccionRequest direccion,
        @NotBlank @TextoAlfanumerico(min = 3, max = 150) @Schema(example = "Pizzeria Roma SRL") String razonSocial,
        @NotBlank @RutDoceDigitos @Schema(example = "123456789012") String rut,
        @TextoAlfanumerico(min = 3, max = 20) @Schema(example = "BROU") String nombreBanco,
        @SoloDigitos(min = 6, max = 20) @Schema(example = "1234567890") String cuentaBancaria,
        @Min(0) @Schema(example = "5") Integer rangoKM,
        @Min(0) @Schema(example = "25.5") Float precioKM, // Added missing comma here
        @ListaMetodosPago @Schema(example = "[\"EFECTIVO\"]") List<MetodoPago> metodosDePago
) {
}