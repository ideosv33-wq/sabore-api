/*
 * Webhook público de Mercado Pago (sin auth de usuario): recibe las notificaciones de pago,
 * valida la firma del secreto de MP y, para eventos de tipo `payment`, autoriza el pago del
 * pedido correlacionado (external_reference). Idempotente: MP reintenta y envía duplicados.
 */
package com.sabore.pedido;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.exception.PagoMercadoPagoException;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Webhooks", description = "Endpoints públicos de integraciones externas")
public class MercadoPagoWebhookController {

	private static final Logger log = LoggerFactory.getLogger(MercadoPagoWebhookController.class);

	private final PagoService pagoService;
	private final PedidoService pedidoService;

	public MercadoPagoWebhookController(PagoService pagoService, PedidoService pedidoService) {
		this.pagoService = pagoService;
		this.pedidoService = pedidoService;
	}

	/*
	 * Notificaciones de Mercado Pago. MP envía el id del recurso como query `data.id` (y lo repite
	 * en el cuerpo); la firma HMAC se calcula sobre ese `data.id`. Respuestas:
	 *  - 401 si la firma no valida.
	 *  - 200 en el resto de los casos manejados (procesado, duplicado, tipo no `payment`), para que
	 *    MP deje de reintentar.
	 *  - 500 (excepción) ante fallos transitorios contra MP, para que MP reintente.
	 */
	@PostMapping("/webhooks/mercadopago")
	@Operation(summary = "Webhook de Mercado Pago", description = "Recibe notificaciones de pago de Mercado Pago.")
	public ResponseEntity<Void> recibirNotificacion(
			@RequestParam(required = false) Map<String, String> params,
			@RequestBody(required = false) Map<String, Object> body,
			@RequestHeader(value = "x-signature", required = false) String xSignature,
			@RequestHeader(value = "x-request-id", required = false) String xRequestId) {

		String type = firstNonBlank(params.get("type"), params.get("topic"), asString(body, "type"));
		String dataId = resolveDataId(params, body);

		if (!pagoService.validarFirmaWebhook(xSignature, xRequestId, dataId)) {
			log.warn("Webhook de Mercado Pago con firma inválida (data.id={})", dataId);
			return ResponseEntity.status(401).build();
		}

		// Sólo nos interesan las notificaciones de pago; el resto se acusa con 200 sin procesar.
		if (type == null || !type.toLowerCase().contains("payment") || dataId == null || dataId.isBlank()) {
			return ResponseEntity.ok().build();
		}

		try {
			pedidoService.procesarPagoWebhook(dataId);
		}
		catch (PagoMercadoPagoException ex) {
			// Fallo consultando MP (posiblemente transitorio): 500 para que MP reintente.
			log.error("Error procesando webhook de Mercado Pago (data.id={}): {}", dataId, ex.getMessage());
			return ResponseEntity.status(500).build();
		}
		return ResponseEntity.ok().build();
	}

	/* Resuelve el id del recurso: query `data.id` o `id`, con fallback al cuerpo {data:{id}}. */
	@SuppressWarnings("unchecked")
	private String resolveDataId(Map<String, String> params, Map<String, Object> body) {
		String fromQuery = firstNonBlank(params.get("data.id"), params.get("id"));
		if (fromQuery != null) {
			return fromQuery;
		}
		if (body != null && body.get("data") instanceof Map<?, ?> data) {
			Object id = ((Map<String, Object>) data).get("id");
			if (id != null) {
				return String.valueOf(id);
			}
		}
		return null;
	}

	private String asString(Map<String, Object> body, String key) {
		if (body == null) {
			return null;
		}
		Object value = body.get(key);
		return value == null ? null : String.valueOf(value);
	}

	private String firstNonBlank(String... values) {
		for (String value : values) {
			if (value != null && !value.isBlank()) {
				return value;
			}
		}
		return null;
	}
}
