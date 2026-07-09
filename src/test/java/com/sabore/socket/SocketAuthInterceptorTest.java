/*
 * Tests unitarios de SocketAuthInterceptor: validación JWT en CONNECT, autorización y
 * revalidación de bloqueo/expiración en SUBSCRIBE, descarte de eventos salientes a cuentas
 * bloqueadas y limpieza en DISCONNECT.
 */
package com.sabore.socket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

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

import com.sabore.auth.JwtService;
import com.sabore.enums.EstadoUsuario;
import com.sabore.pedido.PedidoService;
import com.sabore.usuario.Usuario;
import com.sabore.usuario.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class SocketAuthInterceptorTest {

	private static final String TOKEN = "tokenseguro";
	private static final String MAIL = "cliente@sabore.com";
	private static final String SESSION_ID = "s1";

	@Mock
	private JwtService jwtService;
	@Mock
	private PedidoService pedidoService;
	@Mock
	private UsuarioRepository usuarioRepository;

	private SocketAuthInterceptor interceptor;
	private MessageChannel channel;

	@BeforeEach
	void setUp() {
		interceptor = new SocketAuthInterceptor(jwtService, pedidoService, usuarioRepository);
		channel = mock(MessageChannel.class);
	}

	private void stubTokenValido() {
		when(jwtService.isValid(TOKEN)).thenReturn(true);
		when(jwtService.extractUsername(TOKEN)).thenReturn(MAIL);
	}

	private void stubCuenta(EstadoUsuario estado) {
		Usuario usuario = mock(Usuario.class);
		lenient().when(usuario.getEstado()).thenReturn(estado);
		when(usuarioRepository.findByEmail(MAIL)).thenReturn(Optional.of(usuario));
	}

	private void conectar() {
		interceptor.preSend(frame(StompCommand.CONNECT, SESSION_ID, "Authorization", "Bearer " + TOKEN, null), channel);
	}

	@Test
	void connect_conBearerTokenValido_extraeUsernameYRetornaElMensaje() {
		stubTokenValido();
		Message<?> connect = frame(StompCommand.CONNECT, SESSION_ID, "Authorization", "Bearer " + TOKEN, null);

		Message<?> result = interceptor.preSend(connect, channel);

		assertThat(result).isNotNull();
		StompHeaderAccessor resultAccessor = StompHeaderAccessor.wrap(result);
		assertThat(resultAccessor.getSessionId()).isEqualTo(SESSION_ID);
		assertThat(resultAccessor.getCommand()).isEqualTo(StompCommand.CONNECT);
		verify(jwtService).extractUsername(TOKEN);
	}

	@Test
	void connect_tokenInvalido_lanzaStompAuthException() {
		when(jwtService.isValid(TOKEN)).thenReturn(false);
		Message<?> connect = frame(StompCommand.CONNECT, SESSION_ID, "Authorization", "Bearer " + TOKEN, null);

		assertThatThrownBy(() -> interceptor.preSend(connect, channel))
				.isInstanceOf(StompAuthException.class)
				.hasMessage("Token inválido o expirado");
	}

	@Test
	void connect_sinHeaderAuthorization_lanzaStompAuthException() {
		Message<?> connect = frame(StompCommand.CONNECT, SESSION_ID, null, null, null);

		assertThatThrownBy(() -> interceptor.preSend(connect, channel))
				.isInstanceOf(StompAuthException.class)
				.hasMessage("Falta el token de autenticación");
	}

	@Test
	void subscribe_usuarioAutorizado_retornaElMensaje() {
		stubTokenValido();
		stubCuenta(EstadoUsuario.HABILITADO);
		when(pedidoService.usuarioPuedeVerPedido(MAIL, 123L)).thenReturn(true);
		conectar();

		Message<?> subscribe = frame(StompCommand.SUBSCRIBE, SESSION_ID, null, null, "/topic/pedido/123");

		Message<?> result = interceptor.preSend(subscribe, channel);

		assertThat(result).isNotNull();
		StompHeaderAccessor resultAccessor = StompHeaderAccessor.wrap(result);
		assertThat(resultAccessor.getDestination()).isEqualTo("/topic/pedido/123");
		verify(pedidoService).usuarioPuedeVerPedido(MAIL, 123L);
	}

	@Test
	void subscribe_usuarioNoAutorizado_retornaNull() {
		stubTokenValido();
		stubCuenta(EstadoUsuario.HABILITADO);
		when(pedidoService.usuarioPuedeVerPedido(anyString(), anyLong())).thenReturn(false);
		conectar();

		Message<?> subscribe = frame(StompCommand.SUBSCRIBE, SESSION_ID, null, null, "/topic/pedido/999");

		Message<?> result = interceptor.preSend(subscribe, channel);

		assertThat(result).isNull();
	}

	@Test
	void subscribe_cuentaBloqueadaTrasConectar_retornaNull() {
		stubTokenValido();
		stubCuenta(EstadoUsuario.BLOQUEADO);
		conectar();

		Message<?> subscribe = frame(StompCommand.SUBSCRIBE, SESSION_ID, null, null, "/topic/pedido/123");

		Message<?> result = interceptor.preSend(subscribe, channel);

		assertThat(result).isNull();
	}

	@Test
	void mensajeSaliente_cuentaBloqueada_seDescarta() {
		stubTokenValido();
		stubCuenta(EstadoUsuario.BLOQUEADO);
		conectar();

		Message<?> mensaje = frame(StompCommand.MESSAGE, SESSION_ID, null, null, "/topic/pedido/123");

		Message<?> result = interceptor.preSend(mensaje, channel);

		assertThat(result).isNull();
	}

	@Test
	void mensajeSaliente_cuentaActiva_seEntrega() {
		stubTokenValido();
		stubCuenta(EstadoUsuario.HABILITADO);
		conectar();

		Message<?> mensaje = frame(StompCommand.MESSAGE, SESSION_ID, null, null, "/topic/pedido/123");

		Message<?> result = interceptor.preSend(mensaje, channel);

		assertThat(result).isNotNull();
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
