/*
 * Integración con Mercado Pago (Checkout Pro) para el CU-C4 Realizar pedido.
 * Genera la preferencia de pago a partir del total recalculado en backend, resuelve el estado
 * del pago consultando la API de MP y valida la firma de las notificaciones (webhook).
 * Aislado de PedidoService para no contaminar la lógica de negocio.
 */
package com.sabore.pedido;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.mercadopago.MercadoPagoConfig;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.preference.PreferenceBackUrlsRequest;
import com.mercadopago.client.preference.PreferenceClient;
import com.mercadopago.client.preference.PreferenceItemRequest;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.payment.Payment;
import com.mercadopago.resources.preference.Preference;

import com.sabore.enums.EstadoPago;
import com.sabore.enums.PlataformaPedido;
import com.sabore.exception.PagoMercadoPagoException;

@Service
public class PagoService {

	private static final Logger log = LoggerFactory.getLogger(PagoService.class);

	private static final String MONEDA = "UYU";
	private static final String TITULO_ITEM = "Pedido Sabore";
	private static final String WEBHOOK_PATH = "/webhooks/mercadopago";
	private static final String MOBILE_BRIDGE_PATH = "/pagos/mp-return";
	private static final String HMAC_ALGORITHM = "HmacSHA256";

	private final String accessToken;
	/* Base pública de la API (https en prod): notification_url del webhook y endpoint puente mobile. */
	private final String apiBaseUrl;
	/* URL del front web a la que MP redirige tras el pago (le agrega payment_id, status, etc.). */
	private final String frontendReturnUrl;
	/* Esquema/deep link al que el endpoint puente redirige (302) para volver a la app mobile. */
	private final String mobileReturnUrl;
	/* Secreto de firma del webhook (dashboard de MP). Si está vacío, no se valida la firma (dev). */
	private final String webhookSecret;

	public PagoService(
			@Value("${app.mercadopago.access-token:}") String accessToken,
			@Value("${app.mercadopago.back-url-base:}") String apiBaseUrl,
			@Value("${app.mercadopago.frontend-return-url:}") String frontendReturnUrl,
			@Value("${app.mercadopago.mobile-return-url:webmobile://checkout-return}") String mobileReturnUrl,
			@Value("${app.mercadopago.webhook-secret:}") String webhookSecret) {
		this.accessToken = accessToken;
		this.apiBaseUrl = apiBaseUrl;
		this.frontendReturnUrl = frontendReturnUrl;
		this.mobileReturnUrl = mobileReturnUrl;
		this.webhookSecret = webhookSecret;
	}

	/* Deep link base al que el endpoint puente redirige para volver a la app mobile. */
	public String getMobileReturnUrl() {
		return mobileReturnUrl;
	}

	/*
	 * Resultado de consultar un pago en Mercado Pago: estado traducido a Sabore, la referencia
	 * externa (id del pedido) para correlacionar, y el payment_id consultado.
	 */
	public record PagoMercadoPago(EstadoPago estado, String externalReference, String paymentId) {
	}

	/*
	 * Crea la preferencia de Checkout Pro para un pedido y devuelve su init_point.
	 * El monto se toma del total ya recalculado en backend (no se confía en el front).
	 * Asocia la preferencia al pedido vía externalReference = id del pedido, configura el
	 * notification_url del webhook y las back_urls según la plataforma de origen.
	 */
	public String createPreferenciaMercadoPago(Pedido pedido, PlataformaPedido plataforma) {
		MercadoPagoConfig.setAccessToken(requireAccessToken());

		PreferenceItemRequest item = PreferenceItemRequest.builder()
				.title(TITULO_ITEM)
				.quantity(1)
				.unitPrice(BigDecimal.valueOf(pedido.getTotal()))
				.currencyId(MONEDA)
				.build();

		PreferenceRequest.PreferenceRequestBuilder requestBuilder = PreferenceRequest.builder()
				.items(List.of(item))
				.externalReference(String.valueOf(pedido.getId()));

		// notification_url solo si la API es pública (https): MP con credencial productiva rechaza
		// localhost/http. En dev (localhost) se omite y el webhook se prueba vía túnel público.
		String notificationUrl = buildNotificationUrl();
		if (isHttps(notificationUrl)) {
			requestBuilder.notificationUrl(notificationUrl);
		}

		String retorno = buildReturnUrl(pedido, plataforma);
		if (retorno != null) {
			requestBuilder.backUrls(PreferenceBackUrlsRequest.builder()
					.success(retorno)
					.pending(retorno)
					.failure(retorno)
					.build());
			// auto_return solo en web y con back_url https: MP exige que success sea una URL pública
			// válida cuando se usa auto_return (localhost/http lo hace fallar). En mobile además el
			// retorno pasa por el endpoint puente (302 al esquema custom) y auto_return lo interfiere.
			if (plataforma != PlataformaPedido.MOBILE && isHttps(retorno)) {
				requestBuilder.autoReturn("approved");
			}
		}

		try {
			Preference preference = new PreferenceClient().create(requestBuilder.build());
			pedido.setMercadoPagoPreferenceId(preference.getId());

			String initPoint = preference.getInitPoint();
			if (initPoint == null || initPoint.isBlank()) {
				initPoint = preference.getSandboxInitPoint();
			}
			if (initPoint == null || initPoint.isBlank()) {
				throw new PagoMercadoPagoException(
						"Mercado Pago no devolvió un enlace de pago para el pedido");
			}
			return initPoint;
		}
		catch (MPApiException ex) {
			log.error("Mercado Pago rechazó la creación de la preferencia (status {}): {}",
					ex.getStatusCode(),
					ex.getApiResponse() == null ? "sin cuerpo" : ex.getApiResponse().getContent());
			throw new PagoMercadoPagoException("No se pudo generar el pago en Mercado Pago");
		}
		catch (MPException ex) {
			log.error("No se pudo contactar con Mercado Pago al crear la preferencia", ex);
			throw new PagoMercadoPagoException("No se pudo contactar con Mercado Pago");
		}
	}

	/*
	 * Consulta un pago en Mercado Pago por su payment_id y devuelve su estado traducido junto con
	 * la referencia externa (id del pedido). Usado por el webhook (que sólo conoce el payment_id)
	 * y por la confirmación manual.
	 */
	public PagoMercadoPago consultarPago(String paymentId) {
		MercadoPagoConfig.setAccessToken(requireAccessToken());

		long id;
		try {
			id = Long.parseLong(paymentId.trim());
		}
		catch (NumberFormatException ex) {
			throw new PagoMercadoPagoException("Identificador de pago de Mercado Pago inválido: " + paymentId);
		}

		try {
			Payment payment = new PaymentClient().get(id);
			return new PagoMercadoPago(
					mapEstadoPago(payment.getStatus()), payment.getExternalReference(), paymentId);
		}
		catch (MPApiException ex) {
			throw new PagoMercadoPagoException("No se encontró el pago en Mercado Pago: " + paymentId);
		}
		catch (MPException ex) {
			throw new PagoMercadoPagoException("No se pudo contactar con Mercado Pago");
		}
	}

	/*
	 * Consulta el pago en Mercado Pago por su payment_id, verifica que pertenezca al pedido
	 * (externalReference) y traduce el estado de MP al EstadoPago de Sabore.
	 */
	public EstadoPago validarPagoMercadoPago(String paymentId, Pedido pedido) {
		PagoMercadoPago pago = consultarPago(paymentId);
		if (!String.valueOf(pedido.getId()).equals(pago.externalReference())) {
			throw new PagoMercadoPagoException("El pago no corresponde al pedido indicado");
		}
		return pago.estado();
	}

	/*
	 * Valida la firma HMAC-SHA256 de una notificación del webhook de Mercado Pago.
	 * MP envía la cabecera x-signature (ts=...,v1=...) y x-request-id; el manifiesto firmado es
	 * "id:{data.id};request-id:{x-request-id};ts:{ts};" con el secreto del dashboard.
	 * Si no hay secreto configurado, se omite la validación (entornos sin webhook secret, dev).
	 */
	public boolean validarFirmaWebhook(String xSignature, String xRequestId, String dataId) {
		if (webhookSecret == null || webhookSecret.isBlank()) {
			log.warn("Webhook de Mercado Pago sin secreto configurado: no se valida la firma");
			return true;
		}
		if (xSignature == null || xSignature.isBlank() || dataId == null || dataId.isBlank()) {
			return false;
		}

		String ts = null;
		String v1 = null;
		for (String parte : xSignature.split(",")) {
			String[] kv = parte.split("=", 2);
			if (kv.length != 2) {
				continue;
			}
			String clave = kv[0].trim();
			String valor = kv[1].trim();
			if ("ts".equals(clave)) {
				ts = valor;
			}
			else if ("v1".equals(clave)) {
				v1 = valor;
			}
		}
		if (ts == null || v1 == null) {
			return false;
		}

		String manifest = "id:" + dataId.toLowerCase() + ";request-id:"
				+ (xRequestId == null ? "" : xRequestId) + ";ts:" + ts + ";";
		String esperado = hmacSha256Hex(manifest, webhookSecret);
		return esperado != null && constantTimeEquals(esperado, v1);
	}

	/* Token de acceso obligatorio: si falta, el pago no puede procesarse. */
	private String requireAccessToken() {
		if (accessToken == null || accessToken.isBlank()) {
			throw new PagoMercadoPagoException("Falta configurar el token de acceso de Mercado Pago");
		}
		return accessToken;
	}

	/* notification_url del webhook a partir de la base pública de la API; null si no hay base. */
	private String buildNotificationUrl() {
		String base = normalizarBase(apiBaseUrl);
		return base == null ? null : base + WEBHOOK_PATH;
	}

	/*
	 * URL de retorno (back_url) de Checkout Pro según la plataforma:
	 *  - WEB:    la URL del front web (MP le agrega payment_id, status, external_reference, ...).
	 *  - MOBILE: el endpoint puente /pagos/mp-return de la API, que hace 302 al deep link de la app.
	 * Devuelve null si falta la configuración necesaria para la plataforma.
	 */
	private String buildReturnUrl(Pedido pedido, PlataformaPedido plataforma) {
		return (plataforma == PlataformaPedido.MOBILE)
				? buildMobileReturnUrl()
				: buildWebReturnUrl(pedido);
	}

	/* URL del front web con el pedidoId; MP agrega payment_id/status/external_reference como query. */
	private String buildWebReturnUrl(Pedido pedido) {
		if (frontendReturnUrl == null || frontendReturnUrl.isBlank()) {
			return null;
		}
		String base = frontendReturnUrl.trim();
		String separador = base.contains("?") ? "&" : "?";
		return base + separador + "pedidoId=" + pedido.getId();
	}

	/* Endpoint puente de la API que MP invoca y que redirige (302) al deep link de la app. */
	private String buildMobileReturnUrl() {
		String base = normalizarBase(apiBaseUrl);
		return base == null ? null : base + MOBILE_BRIDGE_PATH;
	}

	/* Normaliza una URL base quitando la barra final; null si viene vacía. */
	private String normalizarBase(String url) {
		if (url == null || url.isBlank()) {
			return null;
		}
		String base = url.trim();
		return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
	}

	/*
	 * true si la URL es pública https. MP con credencial productiva rechaza notification_url y
	 * auto_return que apunten a localhost/http, así que solo se envían cuando la URL es https.
	 */
	private boolean isHttps(String url) {
		return url != null && url.toLowerCase().startsWith("https://");
	}

	/* Traduce el status de Mercado Pago al estado de pago de Sabore. */
	private EstadoPago mapEstadoPago(String status) {
		if (status == null) {
			return EstadoPago.PENDIENTE;
		}
		return switch (status) {
			case "approved" -> EstadoPago.APROBADO;
			case "rejected", "cancelled" -> EstadoPago.RECHAZADO;
			default -> EstadoPago.PENDIENTE;
		};
	}

	/* HMAC-SHA256 en hexadecimal minúscula; null si el algoritmo/clave fallan. */
	private String hmacSha256Hex(String data, String secret) {
		try {
			Mac mac = Mac.getInstance(HMAC_ALGORITHM);
			mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
			byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
			StringBuilder sb = new StringBuilder(hash.length * 2);
			for (byte b : hash) {
				sb.append(Character.forDigit((b >> 4) & 0xF, 16));
				sb.append(Character.forDigit(b & 0xF, 16));
			}
			return sb.toString();
		}
		catch (Exception ex) {
			log.error("No se pudo calcular la firma HMAC del webhook de Mercado Pago", ex);
			return null;
		}
	}

	/* Comparación en tiempo constante para no filtrar información por timing. */
	private boolean constantTimeEquals(String a, String b) {
		byte[] ba = a.getBytes(StandardCharsets.UTF_8);
		byte[] bb = b.getBytes(StandardCharsets.UTF_8);
		if (ba.length != bb.length) {
			return false;
		}
		int result = 0;
		for (int i = 0; i < ba.length; i++) {
			result |= ba[i] ^ bb[i];
		}
		return result == 0;
	}
}
