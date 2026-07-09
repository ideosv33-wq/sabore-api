/*
 * Tests unitarios de WebSocketConfig: registro de endpoint /ws con orígenes CORS restringidos,
 * broker /topic, prefijo /app e interceptores de canal (inbound y outbound).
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

import com.sabore.config.CorsProperties;

class WebSocketConfigTest {

	private static WebSocketConfig config(SocketAuthInterceptor interceptor, CorsProperties cors) {
		return new WebSocketConfig(interceptor, mock(SocketErrorHandler.class), cors);
	}

	@Test
	void configureMessageBroker_habilitaBrokerTopicYPrefijoApp() {
		WebSocketConfig config = config(mock(SocketAuthInterceptor.class), new CorsProperties());
		MessageBrokerRegistry registry = mock(MessageBrokerRegistry.class);

		config.configureMessageBroker(registry);

		verify(registry).enableSimpleBroker("/topic");
		verify(registry).setApplicationDestinationPrefixes("/app");
	}

	@Test
	void registerStompEndpoints_registraWsConOrigenesDeCorsNoComodin() {
		CorsProperties cors = new CorsProperties();
		cors.setAllowedOrigins("https://front.com");
		cors.setAllowedOriginPatterns("http://localhost:*");
		WebSocketConfig config = config(mock(SocketAuthInterceptor.class), cors);
		StompEndpointRegistry endpointRegistry = mock(StompEndpointRegistry.class);
		StompWebSocketEndpointRegistration registration = mock(StompWebSocketEndpointRegistration.class);
		when(endpointRegistry.addEndpoint("/ws")).thenReturn(registration);

		config.registerStompEndpoints(endpointRegistry);

		verify(endpointRegistry).addEndpoint("/ws");
		verify(registration).setAllowedOrigins("https://front.com");
		verify(registration).setAllowedOriginPatterns("http://localhost:*");
	}

	@Test
	void configureClientInboundChannel_registraElInterceptorDeAuth() {
		SocketAuthInterceptor interceptor = mock(SocketAuthInterceptor.class);
		WebSocketConfig config = config(interceptor, new CorsProperties());
		ChannelRegistration registration = mock(ChannelRegistration.class);

		config.configureClientInboundChannel(registration);

		verify(registration).interceptors(interceptor);
	}

	@Test
	void configureClientOutboundChannel_registraElInterceptorDeAuth() {
		SocketAuthInterceptor interceptor = mock(SocketAuthInterceptor.class);
		WebSocketConfig config = config(interceptor, new CorsProperties());
		ChannelRegistration registration = mock(ChannelRegistration.class);

		config.configureClientOutboundChannel(registration);

		verify(registration).interceptors(interceptor);
	}
}
