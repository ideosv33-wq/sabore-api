/*
 * Tests unitarios de la validación de firma del webhook de Mercado Pago (PagoService).
 * No tocan la red ni la API de MP: solo verifican el HMAC-SHA256 del manifiesto.
 */
package com.sabore.pedido;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;

class PagoServiceWebhookTest {

	private static final String SECRET = "clave-webhook-de-prueba";
	private static final String REQUEST_ID = "req-123";
	private static final String DATA_ID = "1234567890";
	private static final String TS = "1700000000";

	private PagoService pagoServiceConSecreto() {
		return new PagoService("token", "http://localhost:8080", "http://front/mp-return",
				"webmobile://checkout-return", SECRET);
	}

	@Test
	void validarFirmaWebhook_firmaValida_devuelveTrue() {
		String v1 = firmaEsperada(DATA_ID, REQUEST_ID, TS, SECRET);
		String xSignature = "ts=" + TS + ",v1=" + v1;

		assertThat(pagoServiceConSecreto().validarFirmaWebhook(xSignature, REQUEST_ID, DATA_ID)).isTrue();
	}

	@Test
	void validarFirmaWebhook_firmaAlterada_devuelveFalse() {
		String xSignature = "ts=" + TS + ",v1=deadbeef";

		assertThat(pagoServiceConSecreto().validarFirmaWebhook(xSignature, REQUEST_ID, DATA_ID)).isFalse();
	}

	@Test
	void validarFirmaWebhook_cabeceraAusente_devuelveFalse() {
		assertThat(pagoServiceConSecreto().validarFirmaWebhook(null, REQUEST_ID, DATA_ID)).isFalse();
	}

	@Test
	void validarFirmaWebhook_sinSecretoConfigurado_devuelveTrue() {
		PagoService sinSecreto = new PagoService("token", "http://localhost:8080", "http://front/mp-return",
				"webmobile://checkout-return", "");

		assertThat(sinSecreto.validarFirmaWebhook("ts=1,v1=x", REQUEST_ID, DATA_ID)).isTrue();
	}

	/* Reproduce el manifiesto "id:{data.id};request-id:{x-request-id};ts:{ts};" y su HMAC-SHA256. */
	private String firmaEsperada(String dataId, String requestId, String ts, String secret) {
		String manifest = "id:" + dataId.toLowerCase() + ";request-id:" + requestId + ";ts:" + ts + ";";
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			byte[] hash = mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8));
			StringBuilder sb = new StringBuilder(hash.length * 2);
			for (byte b : hash) {
				sb.append(Character.forDigit((b >> 4) & 0xF, 16));
				sb.append(Character.forDigit(b & 0xF, 16));
			}
			return sb.toString();
		}
		catch (Exception ex) {
			throw new RuntimeException(ex);
		}
	}
}
