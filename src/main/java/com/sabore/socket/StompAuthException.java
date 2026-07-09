package com.sabore.socket;

/**
 * Señala que un frame STOMP (CONNECT) fue rechazado por autenticación. A diferencia de descartar
 * el mensaje (return null), lanzarla hace que Spring envíe un frame ERROR con el motivo al cliente
 * y cierre la sesión, en vez de dejar el socket colgado sin respuesta. El contenido del ERROR lo
 * controla {@link SocketErrorHandler}.
 */
public class StompAuthException extends RuntimeException {

    public StompAuthException(String motivo) {
        super(motivo);
    }
}
