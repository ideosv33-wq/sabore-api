/*
 * Test de integración del handshake STOMP sobre WebSocket nativo (/ws) con servidor real. Envía
 * frames STOMP crudos y verifica en el wire que:
 *  - un CONNECT autenticado recibe CONNECTED (regresión del cierre WS 1002),
 *  - un CONNECT sin token o con token inválido recibe un frame ERROR con el motivo y cierra el
 *    socket (SocketAuthInterceptor + SocketErrorHandler), en vez de quedar colgado sin respuesta.
 */
package com.sabore.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import com.sabore.auth.JwtService;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = "app.cors.allowed-origin-patterns=http://localhost:*")
class WebSocketConnectIntegrationTest {

	@LocalServerPort
	private int port;

	@Autowired
	private JwtService jwtService;

	@Test
	void connectConTokenValido_recibeConnected() throws Exception {
		CapturingHandler handler = conectar();
		handler.session.sendMessage(new TextMessage(
				connectFrame("Bearer " + jwtService.generateToken("cliente@sabore.com"))));

		String frame = handler.frames.poll(5, TimeUnit.SECONDS);

		assertThat(frame).as("primer frame recibido").startsWith("CONNECTED");
	}

	@Test
	void connectSinToken_recibeErrorYCierraElSocket() throws Exception {
		CapturingHandler handler = conectar();
		handler.session.sendMessage(new TextMessage(connectFrame(null)));

		String frame = handler.frames.poll(5, TimeUnit.SECONDS);

		assertThat(frame).as("frame ERROR con motivo")
				.startsWith("ERROR")
				.contains("Falta el token de autenticación");
		assertThat(handler.closed.await(5, TimeUnit.SECONDS)).as("el socket se cierra").isTrue();
	}

	@Test
	void connectTokenInvalido_recibeError() throws Exception {
		CapturingHandler handler = conectar();
		handler.session.sendMessage(new TextMessage(connectFrame("Bearer no-es-un-jwt")));

		String frame = handler.frames.poll(5, TimeUnit.SECONDS);

		assertThat(frame).startsWith("ERROR").contains("Token inválido o expirado");
	}

	private CapturingHandler conectar() throws Exception {
		WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
		headers.setOrigin("http://localhost:" + port);
		CapturingHandler handler = new CapturingHandler();
		handler.session = new StandardWebSocketClient()
				.execute(handler, headers, URI.create("ws://localhost:" + port + "/ws"))
				.get(5, TimeUnit.SECONDS);
		return handler;
	}

	/** Arma un frame STOMP CONNECT crudo; {@code authHeader} null omite la cabecera Authorization. */
	private static String connectFrame(String authHeader) {
		StringBuilder sb = new StringBuilder("CONNECT\naccept-version:1.2\nhost:localhost\n");
		if (authHeader != null) {
			sb.append("Authorization:").append(authHeader).append('\n');
		}
		return sb.append("\n\0").toString();
	}

	private static final class CapturingHandler extends TextWebSocketHandler {
		private final BlockingQueue<String> frames = new LinkedBlockingQueue<>();
		private final CountDownLatch closed = new CountDownLatch(1);
		private volatile WebSocketSession session;

		@Override
		protected void handleTextMessage(WebSocketSession session, TextMessage message) {
			frames.add(message.getPayload());
		}

		@Override
		public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
			closed.countDown();
		}
	}
}
