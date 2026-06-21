package com.sabore.postventa;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Registrar un reclamo")
public class NewReclamoDTO {
    @NotNull

    @NotNull
    @Schema(example = "1")
    Long idPedido;

    @NotBlank
    @Schema(example = "El pedido llegó incompleto, faltan productos.")
    String motivo;

    // GETTERS
    public Long getIdPedido() {
        return idPedido;
    }
    public String getMotivo() {
        return motivo;
    }
}
