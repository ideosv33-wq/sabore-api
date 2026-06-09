/*
 * DTO de entrada para crear un local
 */
package com.sabore.usuario.local;

import java.util.List;

import com.sabore.enums.MetodoPago;
import com.sabore.usuario.DireccionRequest;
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
import jakarta.validation.constraints.Size;

@Schema(description = "Datos de registro de local y solicitud de habilitación")
public record NewLocalDTO(
        @TextoAlfanumerico(min = 3, max = 20) @Schema(example = "Pizzeria Roma") String nombre,
        @NotBlank @Email @Schema(example = "pizzeria@example.com") String email,
        @PasswordSegura @Schema(example = "Secret1!") String password,
        @NotNull @Valid DireccionRequest direccion,
        @NotBlank @TextoAlfanumerico(min = 3, max = 150) @Schema(example = "Pizzeria Roma SRL") String razonSocial,
        @NotBlank @RutDoceDigitos @Schema(example = "123456789012") String rut,
        @TextoAlfanumerico(min = 3, max = 20) @Schema(example = "BROU") String nombreBanco,
        @SoloDigitos(min = 6, max = 20) @Schema(example = "1234567890") String cuentaBancaria,
        @Min(0) @Schema(example = "5") Integer rangoKM,
        @Min(0) @Schema(example = "25.5") Float precioKM,
        @ListaMetodosPago @Schema(example = "[\"EFECTIVO\"]") List<MetodoPago> metodosDePago,
        @NotBlank(message = "Debe ingresar una descripción gastronómica.")
        @Size(max = 500, message = "La descripción supera el límite de 500 caracteres.")
        @Schema(example = "Ofrecemos pizzas artesanales con ingredientes frescos y locales.")
        String descripcion
) {
}