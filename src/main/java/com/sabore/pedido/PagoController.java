/*
 * Endpoint puente para el retorno de pago en mobile. Mercado Pago no admite esquemas custom
 * (webmobile://) en back_urls: sus back_urls de mobile apuntan a este endpoint https, que
 * responde un 302 al deep link de la app con los datos del pago para que el navegador in-app
 * (expo-web-browser) lo intercepte y devuelva el control a la aplicación.
 */
package com.sabore.pedido;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Pagos", description = "Endpoints públicos del retorno de pago")
public class PagoController {

	private final PagoService pagoService;

	public PagoController(PagoService pagoService) {
		this.pagoService = pagoService;
	}

	/*
	 * Retorno de Checkout Pro en mobile. MP invoca esta URL agregando payment_id, status,
	 * external_reference y preference_id como query params, y respondemos un 302 al deep link de la
	 * app (p. ej. webmobile://checkout-return?pedidoId=...&payment_id=...&status=...).
	 */
	@GetMapping("/pagos/mp-return")
	@Operation(
			summary = "Retorno de pago mobile",
			description = "Redirige (302) al deep link de la app con los datos del pago de Mercado Pago.")
	public ResponseEntity<Void> retornoMobile(
			@RequestParam(name = "payment_id", required = false) String paymentId,
			@RequestParam(name = "status", required = false) String status,
			@RequestParam(name = "external_reference", required = false) String externalReference,
			@RequestParam(name = "preference_id", required = false) String preferenceId) {

		String base = pagoService.getMobileReturnUrl();
		StringBuilder deepLink = new StringBuilder(base);
		// El primer parámetro usa '?' (o '&' si el deep link base ya trae query); el resto '&'.
		boolean[] tieneQuery = { base.contains("?") };
		appendParam(deepLink, tieneQuery, "pedidoId", externalReference);
		appendParam(deepLink, tieneQuery, "payment_id", paymentId);
		appendParam(deepLink, tieneQuery, "status", status);
		appendParam(deepLink, tieneQuery, "preference_id", preferenceId);

		return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(deepLink.toString())).build();
	}

	/* Agrega un query param URL-encoded solo si tiene valor, eligiendo '?' o '&' según corresponda. */
	private void appendParam(StringBuilder url, boolean[] tieneQuery, String clave, String valor) {
		if (valor == null || valor.isBlank()) {
			return;
		}
		url.append(tieneQuery[0] ? '&' : '?')
				.append(clave)
				.append('=')
				.append(URLEncoder.encode(valor, StandardCharsets.UTF_8));
		tieneQuery[0] = true;
	}
}
