package com.sabore.socket;

import com.sabore.auth.JwtService;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoUsuario;
import com.sabore.pedido.PedidoService;
import com.sabore.usuario.UsuarioRepository;
import com.sabore.usuario.local.Local;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SocketAuthInterceptor implements ChannelInterceptor {

    private static final Logger log = LoggerFactory.getLogger(SocketAuthInterceptor.class);

    private final JwtService jwtService;
    private final PedidoService pedidoService;
    private final UsuarioRepository usuarioRepository;
    // Vincula el sessionId del WebSocket con el email del usuario autenticado
    private final Map<String, String> sesionMail = new ConcurrentHashMap<>();
    // Vincula el sessionId con su JWT, para revalidar expiración fuera del CONNECT
    private final Map<String, String> sesionToken = new ConcurrentHashMap<>();

    SocketAuthInterceptor(JwtService jwtService, PedidoService pedidoService, UsuarioRepository usuarioRepository){
        this.jwtService = jwtService;
        this.pedidoService = pedidoService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        try {
            // Accessor de solo lectura para inspeccionar comando/headers/destino. No mutamos
            // ni reconstruimos el mensaje: o lo dejamos pasar tal cual (return message) o lo
            // descartamos (return null). Reconstruir frames que no modificamos —en especial el
            // CONNECTED que atraviesa el canal outbound— corrompía sus headers nativos y hacía
            // que el transporte cerrara el WebSocket con 1002 (protocol error).
            StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);

            String sessionId = accessor.getSessionId();

            // 1. AUTENTICACIÓN (CONNECT): ante fallo lanzamos StompAuthException para que Spring
            //    envíe un frame ERROR con el motivo y cierre el socket (SocketErrorHandler), en vez
            //    de descartar el frame y dejar la conexión colgada sin respuesta.
            if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                String authHeader = accessor.getFirstNativeHeader("Authorization");

                if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                    throw new StompAuthException("Falta el token de autenticación");
                }

                String token = authHeader.replace("Bearer ", "");
                if (!jwtService.isValid(token)) {
                    throw new StompAuthException("Token inválido o expirado");
                }

                String mail = jwtService.extractUsername(token);
                if (mail == null) {
                    throw new StompAuthException("Usuario no encontrado en el token");
                }
                sesionMail.put(sessionId, mail);
                sesionToken.put(sessionId, token);
            }

            // 2. AUTORIZACIÓN (SUBSCRIBE)
            if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
                String mail = sesionMail.get(sessionId);

                if (mail == null) {
                    return denegar(accessor, "Sesión no autenticada");
                }

                // Revalida expiración del token: un socket abierto por mucho tiempo no debe
                // seguir suscribiéndose a topics con un JWT ya vencido.
                String token = sesionToken.get(sessionId);
                if (token == null || !jwtService.isValid(token)) {
                    return denegar(accessor, "Token expirado; reconectar");
                }

                // Revalida el estado de la cuenta: un admin pudo bloquearla tras el CONNECT.
                if (cuentaBloqueada(mail)) {
                    return denegar(accessor, "La cuenta está bloqueada");
                }

                String destino = accessor.getDestination();
                if (destino == null) {
                    return denegar(accessor, "Destino inválido");
                }

                if (destino.startsWith("/topic/pedido/")) {
                    try {
                        String idStr = destino.substring(destino.lastIndexOf('/') + 1);
                        Long idPedido = Long.parseLong(idStr);

                        if (!pedidoService.usuarioPuedeVerPedido(mail, idPedido)) {
                            return denegar(accessor, "No autorizado para ver este pedido #" + idPedido);
                        }
                    } catch (NumberFormatException e) {
                        return denegar(accessor, "Formato de ID de pedido inválido en el destino");
                    }
                }

                if (destino.startsWith("/topic/local/")) {
                    try {
                        String idStr = destino.substring(destino.lastIndexOf('/') + 1);
                        Long idLocal = Long.parseLong(idStr);

                        if (!pedidoService.usuarioPuedeVerLocal(mail, idLocal)) {
                            return denegar(accessor, "No autorizado para ver este local");
                        }
                    } catch (NumberFormatException e) {
                        return denegar(accessor, "Formato de ID de local inválido en el destino");
                    }
                }
            }

            // Evita que clientes falseen e inyecten mensajes
            if (StompCommand.SEND.equals(accessor.getCommand())) {
                return denegar(accessor, "No autorizado a publicar mensajes en este canal");
            }

            // 3. ENTREGA SALIENTE (MESSAGE): no entregar eventos a cuentas bloqueadas, aunque
            //    la suscripción se haya creado antes del bloqueo. Corre en el canal outbound.
            if (StompCommand.MESSAGE.equals(accessor.getCommand())) {
                String mail = sesionMail.get(sessionId);
                if (mail != null && cuentaBloqueada(mail)) {
                    log.warn("Evento descartado hacia sesión {} (cuenta bloqueada)", sessionId);
                    return null;
                }
            }

            // 4. LIMPIEZA
            if (StompCommand.DISCONNECT.equals(accessor.getCommand())) {
                if (sessionId != null) {
                    sesionMail.remove(sessionId);
                    sesionToken.remove(sessionId);
                }
            }

            // Frame no modificado: se reenvía intacto para preservar sus headers STOMP originales.
            return message;

        } catch (StompAuthException e) {
            // Denegación de auth: la propagamos para que Spring envíe el frame ERROR y cierre.
            log.warn("CONNECT rechazado: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Error inesperado en el interceptor de sockets", e);
            return null;
        }
    }

    /**
     * Resuelve el usuario por email y determina si su cuenta está bloqueada
     * (usuario {@code BLOQUEADO} o local {@code BLOQUEADO}). Un usuario inexistente
     * se trata como bloqueado (deniega por defecto).
     */
    private boolean cuentaBloqueada(String mail) {
        return usuarioRepository.findByEmail(mail.trim().toLowerCase())
                .map(usuario -> usuario.getEstado() == EstadoUsuario.BLOQUEADO
                        || (usuario instanceof Local local
                                && local.getEstaHabilitado() == EstadoLocal.BLOQUEADO))
                .orElse(true);
    }

    private Message<?> denegar(StompHeaderAccessor accessor, String motivo) {
        log.warn("Acción de socket denegada. Sesión {}: {}", accessor.getSessionId(), motivo);
        accessor.setHeader("error-message", motivo);
        return null;
    }
}
