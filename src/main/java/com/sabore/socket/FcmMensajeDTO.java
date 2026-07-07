package com.sabore.socket;

import java.util.Map;

public record FcmMensajeDTO(String tokenCliente, String titulo, String cuerpo, Map<String, String> data) {

    /** Notificación sin data payload (solo título y cuerpo). */
    public FcmMensajeDTO(String tokenCliente, String titulo, String cuerpo) {
        this(tokenCliente, titulo, cuerpo, Map.of());
    }
}
