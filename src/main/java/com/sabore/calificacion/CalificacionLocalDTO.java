package com.sabore.calificacion;

/* Calificacion de cliente a  local */

public record CalificacionLocalDTO(
        Integer id,
        Integer puntaje,
        String comentario,
        Long idCliente,
        String nombreCliente,
        String emailCliente,
        Long idLocal,
        String nombreLocal,
        String urlFotoCliente
) {}