/*
 * Test de integración del handshake STOMP sobre WebSocket nativo (/ws) con servidor real:
 * verifica que un CONNECT autenticado recibe el frame CONNECTED (regresión del cierre WS 1002
 * que provocaba reconstruir el frame saliente en SocketAuthInterceptor) y que un CONNECT sin
 * token queda sin respuesta con el socket abierto (el interceptor descarta el frame).
 */
package com.sabore.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import com.sabore.auth.JwtService;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = "app.cors.allowed-origin-patterns=http://localhost:*")
class WebSocketConnectIntegrationTest {

	@LocalServerPort
	private int port;

	@Autowired
	private JwtService jwtService;

	private WebSocketStompClient stompClient;

	@BeforeEach
	void setUp() {
		stompClient = new WebSocketStompClient(new StandardWebSocketClient());
		// Sin latidos: evita requerir un TaskScheduler y mantiene el foco en la negociación STOMP.
		stompClient.setDefaultHeartbeat(new long[] { 0, 0 });
	}

	@AfterEach
	void tearDown() {
		stompClient.stop();
	}

	@Test
	void connectConTokenValido_recibeConnectedYQuedaConectado() throws Exception {
		StompHeaders connectHeaders = new StompHeaders();
		connectHeaders.add("Authorization", "Bearer " + jwtService.generateToken("cliente@sabore.com"));

		CompletableFuture<StompSession> future = stompClient.connectAsync(
				wsUrl(), handshakeHeaders(), connectHeaders, new StompSessionHandlerAdapter() {});

		// Antes del fix, reconstruir el frame CONNECTED saliente cerraba el socket con 1002 y este
		// get() fallaba con ExecutionException en vez de completar la sesión.
		StompSession session = future.get(5, TimeUnit.SECONDS);

		assertThat(session.isConnected()).isTrue();
		session.disconnect();
	}

	@Test
	void connectSinToken_noRecibeRespuestaYSocketQuedaAbierto() {
		CompletableFuture<StompSession> future = stompClient.connectAsync(
				wsUrl(), handshakeHeaders(), new StompHeaders(), new StompSessionHandlerAdapter() {});

		// El interceptor descarta el CONNECT (return null): no llega CONNECTED ni ERROR y el socket
		// no se cierra. Por eso el future nunca completa (TimeoutException), en vez de fallar con
		// ExecutionException que indicaría un cierre del socket.
		assertThatThrownBy(() -> future.get(2, TimeUnit.SECONDS))
				.isInstanceOf(TimeoutException.class);
	}

	private String wsUrl() {
		return "ws://localhost:" + port + "/ws";
	}

	private WebSocketHttpHeaders handshakeHeaders() {
		WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
		headers.setOrigin("http://localhost:" + port);
		return headers;
	}
}
