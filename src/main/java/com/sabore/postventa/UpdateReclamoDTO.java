package com.sabore.postventa;

import com.sabore.enums.EstadoReclamo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Actualizar el estado de un reclamo")
public class UpdateReclamoDTO {

    @NotNull
    @Schema(example = "PROCESADO")
    EstadoReclamo estadoReclamo;

    public EstadoReclamo getEstadoReclamo() {
        return estadoReclamo;
    }
}