/*
 * Tests de seguridad de los endpoints bajo /cliente (singular): sin token deben
 * responder 401, salvo el endpoint legacy público.
 */
package com.sabore.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClienteSecurityIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void getLocales_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(get("/cliente/locales"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void getLocal_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(get("/cliente/local").param("idLocal", "1"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void eliminarCuenta_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(post("/cliente/eliminar-cuenta"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void getPlatos_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(get("/cliente/platos"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void getPlatoById_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(get("/cliente/platos/1"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void getPlatoImagen_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(get("/cliente/platos/1/imagen"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void registrarToken_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(post("/cliente/1/registrar-token"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void platoLegacy_sinToken_noExigeAutenticacion() throws Exception {
		// El endpoint legacy POST /cliente/plato está marcado como público:
		// no debe quedar bajo authenticated().
		int status = mockMvc.perform(post("/cliente/plato").param("idPlato", "999999"))
				.andReturn().getResponse().getStatus();
		assertThat(status).isNotEqualTo(401);
	}
}
