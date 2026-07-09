package com.sabore.socket;

import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.StompSubProtocolErrorHandler;

/**
 * Convierte una {@link StompAuthException} lanzada por {@link SocketAuthInterceptor} en un frame
 * STOMP ERROR con un motivo controlado (sin filtrar detalles internos). Spring lo envía al cliente
 * y luego cierra la sesión, dándole una señal explícita de fallo de autenticación en vez de dejar
 * el socket colgado. Para cualquier otro error se delega al comportamiento por defecto.
 */
@Component
public class SocketErrorHandler extends StompSubProtocolErrorHandler {

    @Override
    public Message<byte[]> handleClientMessageProcessingError(Message<byte[]> clientMessage, Throwable ex) {
        // Spring envuelve la excepción del interceptor en MessageDeliveryException; desenvolvemos.
        Throwable causa = (ex.getCause() != null) ? ex.getCause() : ex;
        if (causa instanceof StompAuthException) {
            StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.ERROR);
            accessor.setMessage(causa.getMessage());
            accessor.setLeaveMutable(true);
            return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
        }
        return super.handleClientMessageProcessingError(clientMessage, ex);
    }
}
