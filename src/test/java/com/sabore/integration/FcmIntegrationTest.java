/*
 * Tests HTTP del registro de token FCM: autenticación, pertenencia (IDOR),
 * validación de token vacío y caso feliz.
 */
package com.sabore.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.auth.JwtService;
import com.sabore.enums.Departamento;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FcmIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private ClienteRepository clienteRepository;

	@Test
	void registrarToken_sinToken_returnsUnauthorized() throws Exception {
		Cliente cliente = persistCliente();

		mockMvc.perform(post("/cliente/" + cliente.getId() + "/registrar-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"abc123\"}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void registrarToken_deOtroCliente_returnsForbidden() throws Exception {
		Cliente propio = persistCliente();
		Cliente ajeno = persistCliente();
		String token = jwtService.generateToken(propio.getEmail());

		mockMvc.perform(post("/cliente/" + ajeno.getId() + "/registrar-token")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"abc123\"}"))
				.andExpect(status().isForbidden());

		assertThat(clienteRepository.findById(ajeno.getId()).orElseThrow().getFcmToken()).isNull();
	}

	@Test
	void registrarToken_tokenVacio_returnsBadRequest() throws Exception {
		Cliente cliente = persistCliente();
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(post("/cliente/" + cliente.getId() + "/registrar-token")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"   \"}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void registrarToken_propio_guardaToken() throws Exception {
		Cliente cliente = persistCliente();
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(post("/cliente/" + cliente.getId() + "/registrar-token")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"fcm-token-xyz\"}"))
				.andExpect(status().isOk());

		assertThat(clienteRepository.findById(cliente.getId()).orElseThrow().getFcmToken())
				.isEqualTo("fcm-token-xyz");
	}

	private Cliente persistCliente() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		long ci = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 100_000_000L;
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		Cliente cliente = new Cliente(
				"cliente-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"Juan",
				"Pérez",
				ci,
				direccion,
				LocalDate.of(1990, 1, 1),
				true);
		return clienteRepository.save(cliente);
	}
}
