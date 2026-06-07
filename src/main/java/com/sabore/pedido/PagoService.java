/*
 * Integración con Mercado Pago (Checkout Pro, sandbox) para el CU-C4 Realizar pedido.
 * Genera la preferencia de pago a partir del total recalculado en backend y valida el pago
 * resuelto fuera de Sabore. Aislado de PedidoService para no contaminar la lógica de negocio.
 */
package com.sabore.pedido;

import java.math.BigDecimal;
import java.util.List;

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
import com.sabore.exception.PagoMercadoPagoException;

@Service
public class PagoService {

	private static final String MONEDA = "UYU";
	private static final String TITULO_ITEM = "Pedido Sabore";

	private final String accessToken;
	private final String backUrlBase;

	public PagoService(
			@Value("${app.mercadopago.access-token:}") String accessToken,
			@Value("${app.mercadopago.back-url-base:}") String backUrlBase) {
		this.accessToken = accessToken;
		this.backUrlBase = backUrlBase;
	}

	/*
	 * Crea la preferencia de Checkout Pro para un pedido y devuelve su init_point.
	 * El monto se toma del total ya recalculado en backend (no se confía en el front).
	 * Asocia la preferencia al pedido vía externalReference = id del pedido y guarda el preferenceId.
	 */
	public String createPreferenciaMercadoPago(Pedido pedido) {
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

		PreferenceBackUrlsRequest backUrls = buildBackUrls(pedido);
		if (backUrls != null) {
			requestBuilder.backUrls(backUrls);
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
			throw new PagoMercadoPagoException("No se pudo generar el pago en Mercado Pago");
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
			assertPagoPerteneceAlPedido(payment, pedido);
			return mapEstadoPago(payment.getStatus());
		}
		catch (MPApiException ex) {
			throw new PagoMercadoPagoException("No se encontró el pago en Mercado Pago: " + paymentId);
		}
		catch (MPException ex) {
			throw new PagoMercadoPagoException("No se pudo contactar con Mercado Pago");
		}
	}

	/* Token de acceso obligatorio: si falta, el pago no puede procesarse. */
	private String requireAccessToken() {
		if (accessToken == null || accessToken.isBlank()) {
			throw new PagoMercadoPagoException("Falta configurar el token de acceso de Mercado Pago");
		}
		return accessToken;
	}

	/* back_urls de Checkout Pro a partir de la URL base; null si no hay base configurada. */
	private PreferenceBackUrlsRequest buildBackUrls(Pedido pedido) {
		if (backUrlBase == null || backUrlBase.isBlank()) {
			return null;
		}
		String base = backUrlBase.endsWith("/") ? backUrlBase.substring(0, backUrlBase.length() - 1) : backUrlBase;
		String retorno = base + "/clientes/yo/pedidos/" + pedido.getId() + "/confirmar-pago";
		return PreferenceBackUrlsRequest.builder()
				.success(retorno)
				.pending(retorno)
				.failure(retorno)
				.build();
	}

	/* Verifica que el pago consultado corresponda al pedido vía externalReference. */
	private void assertPagoPerteneceAlPedido(Payment payment, Pedido pedido) {
		String externalReference = payment.getExternalReference();
		if (externalReference == null || !externalReference.equals(String.valueOf(pedido.getId()))) {
			throw new PagoMercadoPagoException("El pago no corresponde al pedido indicado");
		}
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
}
