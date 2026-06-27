package com.sabore.socket;

import com.sabore.auth.JwtService;
import com.sabore.pedido.PedidoService;
import io.jsonwebtoken.Jwt;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import org.springframework.security.access.AccessDeniedException;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component


public class SocketAuthInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final PedidoService pedidoService;
    private final Map<String, String> sesionMail = new ConcurrentHashMap<>();

    SocketAuthInterceptor(JwtService jwtService, PedidoService pedidoService){
        this.jwtService = jwtService;
        this.pedidoService = pedidoService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel){
        try {
            StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
            String sessionId = accessor.getSessionId();

            if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                String authHeader = accessor.getFirstNativeHeader("Authorization");
                String token = authHeader.replace("Bearer ", "");
                String mail = jwtService.extractUsername(token);
                sesionMail.put(sessionId, mail);
            }

            if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
                String mail = sesionMail.get(sessionId);
                String destino = accessor.getDestination();
                Long idPedido = Long.parseLong(destino.substring(destino.lastIndexOf('/') + 1));

                if (!pedidoService.usuarioPuedeVerPedido(mail, idPedido)) {
                    throw new AccessDeniedException("No autorizado");
                }
            }

            if (StompCommand.DISCONNECT.equals(accessor.getCommand())) {
                sesionMail.remove(sessionId);
            }

            return message;
        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }
    }
}