/*
 * Tests de integración (MockMvc standalone) de MercadoPagoWebhookController: validación de firma,
 * resolución del data.id (query y cuerpo), filtrado por tipo `payment` y códigos de respuesta
 * (401 firma inválida, 200 procesado/ignorado, 500 fallo transitorio). PagoService y PedidoService mockeados.
 */
package com.sabore.pedido;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.sabore.exception.GlobalExceptionHandler;
import com.sabore.exception.PagoMercadoPagoException;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MercadoPagoWebhookControllerTest {

	@Mock
	private PagoService pagoService;
	@Mock
	private PedidoService pedidoService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders
				.standaloneSetup(new MercadoPagoWebhookController(pagoService, pedidoService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@Test
	void notificacion_firmaValidaYTipoPayment_devuelve200YProcesa() throws Exception {
		when(pagoService.validarFirmaWebhook(any(), any(), eq("123"))).thenReturn(true);

		mockMvc.perform(post("/webhooks/mercadopago")
						.param("type", "payment")
						.param("data.id", "123")
						.header("x-signature", "ts=1,v1=abc")
						.header("x-request-id", "req-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"type\":\"payment\",\"data\":{\"id\":\"123\"}}"))
				.andExpect(status().isOk());

		verify(pedidoService).procesarPagoWebhook("123");
	}

	@Test
	void notificacion_firmaInvalida_devuelve401YNoProcesa() throws Exception {
		when(pagoService.validarFirmaWebhook(any(), any(), eq("123"))).thenReturn(false);

		mockMvc.perform(post("/webhooks/mercadopago")
						.param("type", "payment")
						.param("data.id", "123")
						.header("x-signature", "ts=1,v1=malo")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isUnauthorized());

		verify(pedidoService, never()).procesarPagoWebhook(any());
	}

	@Test
	void notificacion_tipoNoPayment_devuelve200SinProcesar() throws Exception {
		when(pagoService.validarFirmaWebhook(any(), any(), any())).thenReturn(true);

		mockMvc.perform(post("/webhooks/mercadopago")
						.param("type", "merchant_order")
						.param("data.id", "999")
						.header("x-signature", "ts=1,v1=abc")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isOk());

		verify(pedidoService, never()).procesarPagoWebhook(any());
	}

	@Test
	void notificacion_dataIdSoloEnCuerpo_loResuelveYProcesa() throws Exception {
		when(pagoService.validarFirmaWebhook(any(), any(), eq("555"))).thenReturn(true);

		mockMvc.perform(post("/webhooks/mercadopago")
						.header("x-signature", "ts=1,v1=abc")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"type\":\"payment\",\"data\":{\"id\":\"555\"}}"))
				.andExpect(status().isOk());

		verify(pedidoService).procesarPagoWebhook("555");
	}

	@Test
	void notificacion_falloTransitorioContraMp_devuelve500ParaQueReintente() throws Exception {
		when(pagoService.validarFirmaWebhook(any(), any(), eq("123"))).thenReturn(true);
		doThrow(new PagoMercadoPagoException("MP caído"))
				.when(pedidoService).procesarPagoWebhook("123");

		mockMvc.perform(post("/webhooks/mercadopago")
						.param("type", "payment")
						.param("data.id", "123")
						.header("x-signature", "ts=1,v1=abc")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isInternalServerError());
	}
}
