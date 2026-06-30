/*
 * Tests unitarios de WebSocketConfig: registro de endpoint /ws, broker /topic, prefijo /app e interceptor de canal.
 */
package com.sabore.socket;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.StompWebSocketEndpointRegistration;

class WebSocketConfigTest {

	@Test
	void configureMessageBroker_habilitaBrokerTopicYPrefijoApp() {
		WebSocketConfig config = new WebSocketConfig(mock(SocketAuthInterceptor.class));
		MessageBrokerRegistry registry = mock(MessageBrokerRegistry.class);

		config.configureMessageBroker(registry);

		verify(registry).enableSimpleBroker("/topic");
		verify(registry).setApplicationDestinationPrefixes("/app");
	}

	@Test
	void registerStompEndpoints_registraWsConOrigenesPermitidos() {
		WebSocketConfig config = new WebSocketConfig(mock(SocketAuthInterceptor.class));
		StompEndpointRegistry endpointRegistry = mock(StompEndpointRegistry.class);
		StompWebSocketEndpointRegistration registration = mock(StompWebSocketEndpointRegistration.class);
		when(endpointRegistry.addEndpoint("/ws")).thenReturn(registration);

		config.registerStompEndpoints(endpointRegistry);

		verify(endpointRegistry).addEndpoint("/ws");
		verify(registration).setAllowedOriginPatterns("*");
	}

	@Test
	void configureClientInboundChannel_registraElInterceptorDeAuth() {
		SocketAuthInterceptor interceptor = mock(SocketAuthInterceptor.class);
		WebSocketConfig config = new WebSocketConfig(interceptor);
		ChannelRegistration registration = mock(ChannelRegistration.class);

		config.configureClientInboundChannel(registration);

		verify(registration).interceptors(interceptor);
	}
}
