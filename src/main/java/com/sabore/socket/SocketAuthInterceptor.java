package com.sabore.socket;

import com.sabore.auth.JwtService;
import com.sabore.pedido.PedidoService;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.stereotype.Component;
import org.springframework.messaging.support.MessageBuilder;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SocketAuthInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final PedidoService pedidoService;
    // Vincula el sessionId del WebSocket con el email del usuario autenticado
    private final Map<String, String> sesionMail = new ConcurrentHashMap<>();

    SocketAuthInterceptor(JwtService jwtService, PedidoService pedidoService){
        this.jwtService = jwtService;
        this.pedidoService = pedidoService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        try {
            // Siempre partimos de un accessor mutable propio, en vez de reusar
            // el que puede venir ya inmutable pegado al mensaje original.
            StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
            accessor.setLeaveMutable(true);

            String sessionId = accessor.getSessionId();

            // 1. AUTENTICACIÓN (CONNECT)
            if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                String authHeader = accessor.getFirstNativeHeader("Authorization");

                if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                    return denegarSuscripcion(accessor, "Falta el token de autenticación o es inválido");
                }

                String token = authHeader.replace("Bearer ", "");
                String mail = jwtService.extractUsername(token);

                if (mail == null) {
                    return denegarSuscripcion(accessor, "Token inválido o usuario no encontrado");
                }
                sesionMail.put(sessionId, mail);
            }

            // 2. AUTORIZACIÓN (SUBSCRIBE)
            if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
                String mail = sesionMail.get(sessionId);

                if (mail == null) {
                    return denegarSuscripcion(accessor, "Sesión no autenticada");
                }

                String destino = accessor.getDestination();
                if (destino == null) {
                    return denegarSuscripcion(accessor, "Destino inválido");
                }

                if (destino.startsWith("/topic/pedido/")) {
                    try {
                        String idStr = destino.substring(destino.lastIndexOf('/') + 1);
                        Long idPedido = Long.parseLong(idStr);

                        if (!pedidoService.usuarioPuedeVerPedido(mail, idPedido)) {
                            return denegarSuscripcion(accessor, "No autorizado para ver este pedido #" + idPedido);
                        }
                    } catch (NumberFormatException e) {
                        return denegarSuscripcion(accessor, "Formato de ID de pedido inválido en el destino");
                    }
                }

                if (destino.startsWith("/topic/local/")) {
                    try {
                        String idStr = destino.substring(destino.lastIndexOf('/') + 1);
                        Long idLocal = Long.parseLong(idStr);

                        if (!pedidoService.usuarioPuedeVerLocal(mail, idLocal)) {
                            return denegarSuscripcion(accessor, "No autorizado para ver este local");
                        }
                    } catch (NumberFormatException e) {
                        return denegarSuscripcion(accessor, "Formato de ID de local inválido en el destino");
                    }
                }
            }

            // Evita que clientes falseen e inyecten mensajes
            if (StompCommand.SEND.equals(accessor.getCommand())) {
                return denegarSuscripcion(accessor, "No autorizado a publicar mensajes en este canal");
            }

            // 3. LIMPIEZA
            if (StompCommand.DISCONNECT.equals(accessor.getCommand())) {
                if (sessionId != null) {
                    sesionMail.remove(sessionId);
                }
            }

            return MessageBuilder.createMessage(message.getPayload(), accessor.getMessageHeaders());

        } catch (Exception e) {
            System.err.println("[SOCKET CRITICAL ERROR] Error inesperado en el interceptor:");
            e.printStackTrace();
            return null;
        }
    }

    private Message<?> denegarSuscripcion(StompHeaderAccessor accessor, String motivo) {
        System.out.println("[SOCKET SECURITY DENIED] Sesión: " + accessor.getSessionId() + " -> " + motivo);
        accessor.setHeader("error-message", motivo);
        return null;
    }
}