/*
 * Tests unitarios de SocketAuthInterceptor: validación JWT en CONNECT, autorización de suscripción y limpieza en DISCONNECT.
 */
package com.sabore.socket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;

import com.sabore.auth.JwtService;
import com.sabore.pedido.PedidoService;

@ExtendWith(MockitoExtension.class)
class SocketAuthInterceptorTest {

	private static final String TOKEN = "tokenseguro";
	private static final String MAIL = "cliente@sabore.com";
	private static final String SESSION_ID = "s1";

	@Mock
	private JwtService jwtService;
	@Mock
	private PedidoService pedidoService;

	private SocketAuthInterceptor interceptor;
	private MessageChannel channel;

	@BeforeEach
	void setUp() {
		interceptor = new SocketAuthInterceptor(jwtService, pedidoService);
		channel = mock(MessageChannel.class);
	}

	@Test
	void connect_conBearerToken_extraeUsernameYRetornaElMensaje() {
		when(jwtService.extractUsername(TOKEN)).thenReturn(MAIL);
		Message<?> connect = frame(StompCommand.CONNECT, SESSION_ID, "Authorization", "Bearer " + TOKEN, null);

		Message<?> result = interceptor.preSend(connect, channel);

		assertThat(result).isNotNull();
		StompHeaderAccessor resultAccessor = StompHeaderAccessor.wrap(result);
		assertThat(resultAccessor.getSessionId()).isEqualTo(SESSION_ID);
		assertThat(resultAccessor.getCommand()).isEqualTo(StompCommand.CONNECT);
		verify(jwtService).extractUsername(TOKEN);
	}

	@Test
	void subscribe_usuarioAutorizado_retornaElMensaje() {
		when(jwtService.extractUsername(TOKEN)).thenReturn(MAIL);
		when(pedidoService.usuarioPuedeVerPedido(MAIL, 123L)).thenReturn(true);
		interceptor.preSend(frame(StompCommand.CONNECT, SESSION_ID, "Authorization", "Bearer " + TOKEN, null), channel);

		Message<?> subscribe = frame(StompCommand.SUBSCRIBE, SESSION_ID, null, null, "/topic/pedido/123");

		Message<?> result = interceptor.preSend(subscribe, channel);

		assertThat(result).isNotNull();
		StompHeaderAccessor resultAccessor = StompHeaderAccessor.wrap(result);
		assertThat(resultAccessor.getDestination()).isEqualTo("/topic/pedido/123");
		verify(pedidoService).usuarioPuedeVerPedido(MAIL, 123L);
	}

	@Test
	void subscribe_usuarioNoAutorizado_retornaNull() {
		when(jwtService.extractUsername(TOKEN)).thenReturn(MAIL);
		when(pedidoService.usuarioPuedeVerPedido(anyString(), anyLong())).thenReturn(false);
		interceptor.preSend(frame(StompCommand.CONNECT, SESSION_ID, "Authorization", "Bearer " + TOKEN, null), channel);

		Message<?> subscribe = frame(StompCommand.SUBSCRIBE, SESSION_ID, null, null, "/topic/pedido/999");

		Message<?> result = interceptor.preSend(subscribe, channel);

		assertThat(result).isNull();
	}

	@Test
	void disconnect_retornaElMensajeSinError() {
		Message<?> disconnect = frame(StompCommand.DISCONNECT, SESSION_ID, null, null, null);

		Message<?> result = interceptor.preSend(disconnect, channel);

		assertThat(result).isNotNull();
		StompHeaderAccessor resultAccessor = StompHeaderAccessor.wrap(result);
		assertThat(resultAccessor.getSessionId()).isEqualTo(SESSION_ID);
		assertThat(resultAccessor.getCommand()).isEqualTo(StompCommand.DISCONNECT);
	}

	private static Message<?> frame(StompCommand command, String sessionId, String headerName, String headerValue,
			String destination) {
		StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
		accessor.setSessionId(sessionId);
		if (headerName != null) {
			accessor.addNativeHeader(headerName, headerValue);
		}
		if (destination != null) {
			accessor.setDestination(destination);
		}
		return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
	}
}
