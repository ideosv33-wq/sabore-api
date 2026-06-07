package com.sabore.solicitud;

import com.sabore.enums.EstadoSolicitud;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Schema(description = "Respuesta de una solicitud de habilitación")
public record SolicitudResponse(
        Long id,
        Long localId,
        String descripcion,
        EstadoSolicitud estado,
        Instant creadoEn,
        List<String> imagenes) {

    public static SolicitudResponse from(Solicitud solicitud) {
        return new SolicitudResponse(
                solicitud.getId(),
                solicitud.getLocal().getId(),
                solicitud.getDescripcion(),
                solicitud.getEstado(),
                solicitud.getCreadoEn(),
                solicitud.getImagenes().stream()
                        .sorted(Comparator.comparingInt(SolicitudImagen::getOrden))
                        .map(SolicitudImagen::getRutaRelativa)
                        .toList()
        );
    }
}