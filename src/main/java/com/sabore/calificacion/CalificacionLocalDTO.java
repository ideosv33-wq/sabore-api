package com.sabore.calificacion;

/* Calificacion de cliente a  local */

import com.sabore.enums.TipoCalificacion;
import java.time.Instant;

public record CalificacionLocalDTO(
        Integer id,
        Integer puntaje,
        String comentario,
        Instant fecha,
        Long idCliente,
        String nombreCliente,
        Long idLocal,
        String nombreLocal,
        TipoCalificacion tipo,
        String urlFotoCalifica
) {}