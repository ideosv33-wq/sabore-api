/*
 * Tests unitarios de PagoService: preferencias Checkout Pro, consulta y validación de pagos.
 * Interceptan los clientes construidos por el SDK para ejecutar la lógica real sin red ni credenciales.
 */
package com.sabore.pedido;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;

import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.preference.PreferenceClient;
import com.mercadopago.client.preference.PreferenceItemRequest;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.net.MPResponse;
import com.mercadopago.resources.payment.Payment;
import com.mercadopago.resources.preference.Preference;
import com.sabore.enums.EstadoPago;
import com.sabore.enums.PlataformaPedido;
import com.sabore.exception.PagoMercadoPagoException;
import com.sabore.support.ClienteBuilder;
import com.sabore.support.LocalBuilder;
import com.sabore.support.PedidoBuilder;

class PagoServiceTest {

	private static final String TOKEN = "access-token-test";
	private static final Long PEDIDO_ID = 42L;
	private static final String PAYMENT_ID = "123456";

	@Test
	void getMobileReturnUrl_configurada_devuelveDeepLink() {
		PagoService service = service(TOKEN, "https://api.test", "https://web.test/return",
				"sabore://checkout", "secret");

		assertThat(service.getMobileReturnUrl()).isEqualTo("sabore://checkout");
	}

	@Test
	void createPreferenciaMercadoPago_sinAccessToken_lanzaExcepcionAntesDelSdk() {
		PagoService service = service(" ", "https://api.test", "https://web.test/return",
				"sabore://checkout", "secret");

		try (MockedConstruction<PreferenceClient> construccion = mockConstruction(PreferenceClient.class)) {
			assertThatThrownBy(() -> service.createPreferenciaMercadoPago(pedido(), PlataformaPedido.WEB))
					.isInstanceOf(PagoMercadoPagoException.class)
					.hasMessageContaining("token de acceso");
			assertThat(construccion.constructed()).isEmpty();
		}
	}

	@Test
	void createPreferenciaMercadoPago_webHttps_construyeRequestCompleto() throws Exception {
		PagoService service = service(TOKEN, " https://api.test/ ", "https://web.test/return",
				"sabore://checkout", "secret");
		Pedido pedido = pedido();
		Preference preference = preference("pref-1", "https://mp.test/init", null);

		try (MockedConstruction<PreferenceClient> construccion = preferenceClientReturning(preference)) {
			String result = service.createPreferenciaMercadoPago(pedido, PlataformaPedido.WEB);

			assertThat(result).isEqualTo("https://mp.test/init");
			assertThat(pedido.getMercadoPagoPreferenceId()).isEqualTo("pref-1");
			PreferenceRequest request = capturedRequest(construccion);
			assertThat(request.getExternalReference()).isEqualTo(PEDIDO_ID.toString());
			assertThat(request.getNotificationUrl()).isEqualTo("https://api.test/webhooks/mercadopago");
			assertThat(request.getAutoReturn()).isEqualTo("approved");
			assertThat(request.getBackUrls().getSuccess()).isEqualTo("https://web.test/return?pedidoId=42");
			assertThat(request.getBackUrls().getPending()).isEqualTo(request.getBackUrls().getSuccess());
			assertThat(request.getBackUrls().getFailure()).isEqualTo(request.getBackUrls().getSuccess());
			assertThat(request.getItems()).singleElement().satisfies(item -> assertItem(item, pedido));
		}
	}

	@Test
	void createPreferenciaMercadoPago_webHttp_omiteNotificationYAutoReturnPeroConservaBackUrl() throws Exception {
		PagoService service = service(TOKEN, "http://localhost:8080/", " http://localhost:5173/return?origen=mp ",
				"sabore://checkout", "secret");
		Preference preference = preference("pref-2", "http://mp.test/init", null);

		try (MockedConstruction<PreferenceClient> construccion = preferenceClientReturning(preference)) {
			service.createPreferenciaMercadoPago(pedido(), PlataformaPedido.WEB);

			PreferenceRequest request = capturedRequest(construccion);
			assertThat(request.getNotificationUrl()).isNull();
			assertThat(request.getAutoReturn()).isNull();
			assertThat(request.getBackUrls().getSuccess())
					.isEqualTo("http://localhost:5173/return?origen=mp&pedidoId=42");
		}
	}

	@Test
	void createPreferenciaMercadoPago_mobile_usaPuenteApiSinAutoReturn() throws Exception {
		PagoService service = service(TOKEN, "https://api.test/", "https://web.test/return",
				"sabore://checkout", "secret");
		Preference preference = preference("pref-3", "https://mp.test/mobile", null);

		try (MockedConstruction<PreferenceClient> construccion = preferenceClientReturning(preference)) {
			service.createPreferenciaMercadoPago(pedido(), PlataformaPedido.MOBILE);

			PreferenceRequest request = capturedRequest(construccion);
			assertThat(request.getBackUrls().getSuccess()).isEqualTo("https://api.test/pagos/mp-return");
			assertThat(request.getAutoReturn()).isNull();
		}
	}

	@Test
	void createPreferenciaMercadoPago_sinBaseDeRetorno_omiteBackUrls() throws Exception {
		PagoService service = service(TOKEN, " ", " ", "sabore://checkout", "secret");
		Preference preference = preference("pref-4", "https://mp.test/init", null);

		try (MockedConstruction<PreferenceClient> construccion = preferenceClientReturning(preference)) {
			service.createPreferenciaMercadoPago(pedido(), PlataformaPedido.MOBILE);

			PreferenceRequest request = capturedRequest(construccion);
			assertThat(request.getNotificationUrl()).isNull();
			assertThat(request.getBackUrls()).isNull();
			assertThat(request.getAutoReturn()).isNull();
		}
	}

	@Test
	void createPreferenciaMercadoPago_sinInitPoint_usaSandboxInitPoint() throws Exception {
		Preference preference = preference("pref-5", " ", "https://sandbox.test/init");

		try (MockedConstruction<PreferenceClient> ignored = preferenceClientReturning(preference)) {
			assertThat(defaultService().createPreferenciaMercadoPago(pedido(), PlataformaPedido.WEB))
					.isEqualTo("https://sandbox.test/init");
		}
	}

	@Test
	void createPreferenciaMercadoPago_sinNingunEnlace_lanzaExcepcion() throws Exception {
		Preference preference = preference("pref-6", null, " ");

		try (MockedConstruction<PreferenceClient> ignored = preferenceClientReturning(preference)) {
			assertThatThrownBy(() -> defaultService().createPreferenciaMercadoPago(pedido(), PlataformaPedido.WEB))
					.isInstanceOf(PagoMercadoPagoException.class)
					.hasMessageContaining("no devolvió un enlace");
		}
	}

	@Test
	void createPreferenciaMercadoPago_errorApi_traduceExcepcion() throws Exception {
		MPApiException exception = new MPApiException("rechazado",
				new MPResponse(400, Map.of(), "request inválido"));
		try (MockedConstruction<PreferenceClient> ignored = mockConstruction(PreferenceClient.class,
				(mock, context) -> when(mock.create(any(PreferenceRequest.class))).thenThrow(exception))) {

			assertThatThrownBy(() -> defaultService().createPreferenciaMercadoPago(pedido(), PlataformaPedido.WEB))
					.isInstanceOf(PagoMercadoPagoException.class)
					.hasMessageContaining("generar el pago");
		}
	}

	@Test
	void createPreferenciaMercadoPago_errorConexion_traduceExcepcion() throws Exception {
		try (MockedConstruction<PreferenceClient> ignored = mockConstruction(PreferenceClient.class,
				(mock, context) -> when(mock.create(any(PreferenceRequest.class)))
						.thenThrow(new MPException("sin conexión")))) {

			assertThatThrownBy(() -> defaultService().createPreferenciaMercadoPago(pedido(), PlataformaPedido.WEB))
					.isInstanceOf(PagoMercadoPagoException.class)
					.hasMessageContaining("contactar con Mercado Pago");
		}
	}

	@Test
	void consultarPago_identificadorInvalido_lanzaExcepcionAntesDelSdk() {
		try (MockedConstruction<PaymentClient> construccion = mockConstruction(PaymentClient.class)) {
			assertThatThrownBy(() -> defaultService().consultarPago("abc"))
					.isInstanceOf(PagoMercadoPagoException.class)
					.hasMessageContaining("inválido");
			assertThat(construccion.constructed()).isEmpty();
		}
	}

	@ParameterizedTest(name = "status {0} -> {1}")
	@MethodSource("estadosMercadoPago")
	void consultarPago_statusMapeado_devuelveEstadoEsperado(String status, EstadoPago esperado) throws Exception {
		Payment payment = payment(status, PEDIDO_ID.toString());
		try (MockedConstruction<PaymentClient> construccion = paymentClientReturning(payment)) {
			PagoService.PagoMercadoPago result = defaultService().consultarPago("  " + PAYMENT_ID + " ");

			assertThat(result.estado()).isEqualTo(esperado);
			assertThat(result.externalReference()).isEqualTo(PEDIDO_ID.toString());
			assertThat(result.paymentId()).isEqualTo("  " + PAYMENT_ID + " ");
			verify(construccion.constructed().getFirst()).get(Long.valueOf(PAYMENT_ID));
		}
	}

	@Test
	void consultarPago_errorApi_lanzaPagoNoEncontrado() throws Exception {
		MPApiException exception = new MPApiException("not found", new MPResponse(404, Map.of(), "{}"));
		try (MockedConstruction<PaymentClient> ignored = mockConstruction(PaymentClient.class,
				(mock, context) -> when(mock.get(any(Long.class))).thenThrow(exception))) {

			assertThatThrownBy(() -> defaultService().consultarPago(PAYMENT_ID))
					.isInstanceOf(PagoMercadoPagoException.class)
					.hasMessageContaining("No se encontró el pago");
		}
	}

	@Test
	void consultarPago_errorConexion_lanzaExcepcionDeDominio() throws Exception {
		try (MockedConstruction<PaymentClient> ignored = mockConstruction(PaymentClient.class,
				(mock, context) -> when(mock.get(any(Long.class))).thenThrow(new MPException("timeout")))) {

			assertThatThrownBy(() -> defaultService().consultarPago(PAYMENT_ID))
					.isInstanceOf(PagoMercadoPagoException.class)
					.hasMessageContaining("contactar con Mercado Pago");
		}
	}

	@Test
	void validarPagoMercadoPago_referenciaCorrecta_devuelveEstado() throws Exception {
		try (MockedConstruction<PaymentClient> ignored = paymentClientReturning(
				payment("approved", PEDIDO_ID.toString()))) {

			assertThat(defaultService().validarPagoMercadoPago(PAYMENT_ID, pedido()))
					.isEqualTo(EstadoPago.APROBADO);
		}
	}

	@Test
	void validarPagoMercadoPago_referenciaDeOtroPedido_lanzaExcepcion() throws Exception {
		try (MockedConstruction<PaymentClient> ignored = paymentClientReturning(payment("approved", "999"))) {

			assertThatThrownBy(() -> defaultService().validarPagoMercadoPago(PAYMENT_ID, pedido()))
					.isInstanceOf(PagoMercadoPagoException.class)
					.hasMessageContaining("no corresponde al pedido");
		}
	}

	private static Stream<Arguments> estadosMercadoPago() {
		return Stream.of(
				Arguments.of("approved", EstadoPago.APROBADO),
				Arguments.of("rejected", EstadoPago.RECHAZADO),
				Arguments.of("cancelled", EstadoPago.RECHAZADO),
				Arguments.of("pending", EstadoPago.PENDIENTE),
				Arguments.of("in_process", EstadoPago.PENDIENTE),
				Arguments.of(null, EstadoPago.PENDIENTE));
	}

	private PagoService defaultService() {
		return service(TOKEN, "https://api.test", "https://web.test/return", "sabore://checkout", "secret");
	}

	private PagoService service(String token, String apiBase, String frontendReturn, String mobileReturn,
			String webhookSecret) {
		return new PagoService(token, apiBase, frontendReturn, mobileReturn, webhookSecret);
	}

	private Pedido pedido() {
		return PedidoBuilder.unPedido(
				ClienteBuilder.unCliente().withId(1L).build(),
				LocalBuilder.unLocal().withId(2L).build())
				.total(321.5f)
				.withId(PEDIDO_ID)
				.build();
	}

	private Preference preference(String id, String initPoint, String sandboxInitPoint) {
		Preference preference = mock(Preference.class);
		when(preference.getId()).thenReturn(id);
		when(preference.getInitPoint()).thenReturn(initPoint);
		when(preference.getSandboxInitPoint()).thenReturn(sandboxInitPoint);
		return preference;
	}

	private Payment payment(String status, String externalReference) {
		Payment payment = mock(Payment.class);
		when(payment.getStatus()).thenReturn(status);
		when(payment.getExternalReference()).thenReturn(externalReference);
		return payment;
	}

	private MockedConstruction<PreferenceClient> preferenceClientReturning(Preference preference) {
		return mockConstruction(PreferenceClient.class,
				(mock, context) -> when(mock.create(any(PreferenceRequest.class))).thenReturn(preference));
	}

	private MockedConstruction<PaymentClient> paymentClientReturning(Payment payment) {
		return mockConstruction(PaymentClient.class,
				(mock, context) -> when(mock.get(any(Long.class))).thenReturn(payment));
	}

	private PreferenceRequest capturedRequest(MockedConstruction<PreferenceClient> construccion) throws Exception {
		PreferenceClient client = construccion.constructed().getFirst();
		ArgumentCaptor<PreferenceRequest> captor = ArgumentCaptor.forClass(PreferenceRequest.class);
		verify(client).create(captor.capture());
		return captor.getValue();
	}

	private void assertItem(PreferenceItemRequest item, Pedido pedido) {
		assertThat(item.getTitle()).isEqualTo("Pedido Sabore");
		assertThat(item.getQuantity()).isEqualTo(1);
		assertThat(item.getUnitPrice()).isEqualByComparingTo(BigDecimal.valueOf(pedido.getTotal()));
		assertThat(item.getCurrencyId()).isEqualTo("UYU");
	}
}
