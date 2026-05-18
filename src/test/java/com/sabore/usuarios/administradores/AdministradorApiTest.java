/*
 * Tests del administrador inicial y endpoints /administradores.
 */
package com.sabore.usuarios.administradores;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sabore.auth.dto.LoginRequest;
import com.sabore.usuarios.administradores.dto.UpdateAdministradorRequest;
import com.sabore.usuarios.clientes.dto.CreateClienteRequest;
import com.sabore.usuarios.clientes.dto.DireccionRequest;
import com.sabore.usuarios.enums.Departamento;

@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AdministradorApiTest {

	private static final String ADMIN_EMAIL = "admin@sabore.com";
	private static final String INITIAL_PASSWORD = "sabore";
	private static final String NEW_PASSWORD = "Secret1!";
	private static final String CLIENTE_PASSWORD = "Secret1!";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	@Order(1)
	void getCurrentAdministrador_afterStartup_returnsSeededAdmin() throws Exception {
		String token = loginReturnAccessToken(ADMIN_EMAIL, INITIAL_PASSWORD);
		mockMvc.perform(get("/administradores/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.email").value(ADMIN_EMAIL))
				.andExpect(jsonPath("$.rol").value("ADMINISTRADOR"));
	}

	@Test
	@Order(2)
	void updateAdministradorPassword_thenLoginWithNewPassword() throws Exception {
		String token = loginReturnAccessToken(ADMIN_EMAIL, INITIAL_PASSWORD);
		mockMvc.perform(put("/administradores/yo")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new UpdateAdministradorRequest(NEW_PASSWORD))))
				.andExpect(status().isOk());
		loginReturnAccessToken(ADMIN_EMAIL, NEW_PASSWORD);
	}

	@Test
	@Order(3)
	void getAllClientes_adminToken_includesBlockedClientes() throws Exception {
		String clienteEmail = uniqueEmail("blocked-list");
		registerCliente(clienteEmail, uniqueCi());
		String clienteToken = loginReturnAccessToken(clienteEmail, CLIENTE_PASSWORD);
		mockMvc.perform(delete("/clientes/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteToken))
				.andExpect(status().isNoContent());

		String adminToken = loginReturnAccessToken(ADMIN_EMAIL, NEW_PASSWORD);
		mockMvc.perform(get("/clientes").header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].email", hasItem(clienteEmail)))
				.andExpect(jsonPath("$[?(@.email == '" + clienteEmail + "')].estado").value("BLOQUEADO"));
	}

	@Test
	@Order(4)
	void administradorEndpoints_clienteToken_returns403() throws Exception {
		String clienteEmail = uniqueEmail("cli");
		registerCliente(clienteEmail, uniqueCi());
		String clienteToken = loginReturnAccessToken(clienteEmail, CLIENTE_PASSWORD);
		mockMvc.perform(get("/administradores/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteToken))
				.andExpect(status().isForbidden());
	}

	private static String uniqueEmail(String prefix) {
		return prefix + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12) + "@test.local";
	}

	private static long uniqueCi() {
		return 4_000_000L + Math.abs(UUID.randomUUID().getMostSignificantBits() % 5_000_000L);
	}

	private void registerCliente(String email, long ci) throws Exception {
		var request = new CreateClienteRequest(
				email,
				CLIENTE_PASSWORD,
				"María",
				"García",
				ci,
				new DireccionRequest(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 1234, 501),
				LocalDate.of(1990, 5, 15));
		mockMvc.perform(post("/clientes")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(request)))
				.andExpect(status().isCreated());
	}

	private String loginReturnAccessToken(String email, String password) throws Exception {
		String body = mockMvc.perform(post("/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		return objectMapper.readTree(body).get("accessToken").asText();
	}
}
