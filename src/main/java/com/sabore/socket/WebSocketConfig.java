package com.sabore.socket;

import java.util.List;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.StompWebSocketEndpointRegistration;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import com.sabore.config.CorsProperties;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final SocketAuthInterceptor socketAuthInterceptor;
    private final CorsProperties corsProperties;

    WebSocketConfig(@Lazy SocketAuthInterceptor socketAuthInterceptor, CorsProperties corsProperties){
        this.socketAuthInterceptor = socketAuthInterceptor;
        this.corsProperties = corsProperties;
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Mismos orígenes que CORS HTTP (SecurityConfig): no usar "*" (permitiría el handshake
        // WebSocket desde cualquier sitio). Vacío => Spring rechaza cross-origin (solo same-origin).
        StompWebSocketEndpointRegistration endpoint = registry.addEndpoint("/ws");
        List<String> origins = corsProperties.allowedOriginList();
        if (!origins.isEmpty()) {
            endpoint.setAllowedOrigins(origins.toArray(String[]::new));
        }
        List<String> originPatterns = corsProperties.allowedOriginPatternList();
        if (!originPatterns.isEmpty()) {
            endpoint.setAllowedOriginPatterns(originPatterns.toArray(String[]::new));
        }
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(socketAuthInterceptor);
    }

    @Override
    public void configureClientOutboundChannel(ChannelRegistration registration) {
        // Revalida en la entrega saliente: una cuenta bloqueada tras conectar deja de recibir
        // eventos aunque su suscripción siga abierta (MEDIO-2).
        registration.interceptors(socketAuthInterceptor);
    }
}
