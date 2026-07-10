/*
 * Tests de integración (MockMvc standalone) de PagoController: el endpoint puente /pagos/mp-return
 * redirige (302) al deep link de la app con los datos del pago, omitiendo los params ausentes.
 */
package com.sabore.pedido;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PagoControllerTest {

	@Mock
	private PagoService pagoService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		when(pagoService.getMobileReturnUrl()).thenReturn("webmobile://checkout-return");
		mockMvc = MockMvcBuilders.standaloneSetup(new PagoController(pagoService)).build();
	}

	@Test
	void mpReturn_conParams_redirige302AlDeepLink() throws Exception {
		mockMvc.perform(get("/pagos/mp-return")
						.param("payment_id", "pay1")
						.param("status", "approved")
						.param("external_reference", "600")
						.param("preference_id", "pref9"))
				.andExpect(status().isFound())
				.andExpect(redirectedUrl(
						"webmobile://checkout-return?pedidoId=600&payment_id=pay1&status=approved&preference_id=pref9"));
	}

	@Test
	void mpReturn_sinExternalReference_omiteParamYUsaPrimerSeparador() throws Exception {
		mockMvc.perform(get("/pagos/mp-return")
						.param("payment_id", "pay1")
						.param("status", "approved"))
				.andExpect(status().isFound())
				.andExpect(redirectedUrl("webmobile://checkout-return?payment_id=pay1&status=approved"));
	}

	@Test
	void mpReturn_sinParams_redirigeAlDeepLinkBase() throws Exception {
		mockMvc.perform(get("/pagos/mp-return"))
				.andExpect(status().isFound())
				.andExpect(header().string("Location", "webmobile://checkout-return"));
	}
}
