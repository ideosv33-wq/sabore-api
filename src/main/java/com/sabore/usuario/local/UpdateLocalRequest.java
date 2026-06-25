package com.sabore.usuario.local;

import com.sabore.usuario.DireccionRequest;
import com.sabore.validation.PasswordSegura;
import com.sabore.validation.TextoAlfanumerico;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

@Schema(description = "Actualización parcial del local")
public record UpdateLocalRequest(

        @TextoAlfanumerico(min = 3, max = 20) @Schema(example = "Pizzeria Roma") String nombre,
        @PasswordSegura @Schema(example = "Secret1!") String password,
        @Valid DireccionRequest direccion,
        @Min(0) @Schema(example = "5") Integer rangoKM,
        @Min(0) @Schema(example = "25.5") Float precioKM

){
}
