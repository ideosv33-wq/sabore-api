package com.sabore.calificacion;

/* Calificacion de cliente a  local */

import com.sabore.enums.TipoCalificacion;
import java.util.Date;

public record CalificacionLocalDTO(
        Integer id,
        Integer puntaje,
        String comentario,
        Date fecha,
        Long idCliente,
        String nombreCliente,
        Long idLocal,
        String nombreLocal,
        TipoCalificacion tipo,
        String urlFotoCalifica
) {}