/*
 * PLANTILLA — Test de integración HTTP (SpringBootTest + MockMvc + H2 real).
 * Copiá este archivo al package de la feature (espejando main), renombralo a
 * <Feature>IntegrationTest, quitá @Disabled y completá los TODO.
 */
package com.sabore.templates;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.auth.JwtService;
import com.sabore.support.AuthTestSupport;

@Disabled("Plantilla de referencia: no se ejecuta. Copiar al package de la feature.")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional // rollback por test: la BD H2 queda limpia entre casos.
class IntegrationTestTemplate {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtService jwtService;

	// TODO: @Autowired los repositorios reales que necesites para persistir el escenario.
	// @Autowired private FooRepository fooRepository;

	// TODO: @MockitoBean SOLO para dependencias externas (Mercado Pago, mail, etc.).
	// @MockitoBean private PagoService pagoService;

	@Test
	void endpoint_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(get("/ruta/protegida"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void endpoint_conToken_returnsOk() throws Exception {
		// Arrange: persistí el escenario con los Builder de support/ + el repositorio.
		// Cliente cliente = fooRepository.save(ClienteBuilder.unCliente().build());
		AuthTestSupport auth = new AuthTestSupport(jwtService);
		String email = "cliente@test.com"; // TODO: usar cliente.getEmail()

		// Act + Assert: el header sale del helper de auth.
		mockMvc.perform(get("/ruta/protegida")
						.header(HttpHeaders.AUTHORIZATION, auth.bearer(email)))
				.andExpect(status().isOk());
		// .andExpect(jsonPath("$.campo").value(...)); // TODO: aserciones de contrato
	}
}
