/*
 * Tests de integración de clientes y autenticación: registro, login, JWT, propiedad, CRUD y foto.
 */
package com.sabore.usuarios.clientes;

import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sabore.auth.dto.LoginRequest;
import com.sabore.usuarios.clientes.dto.CreateClienteRequest;
import com.sabore.usuarios.clientes.dto.DireccionRequest;
import com.sabore.usuarios.clientes.dto.UpdateClienteRequest;
import com.sabore.usuarios.enums.Departamento;

@SpringBootTest
@AutoConfigureMockMvc
class ClienteAndAuthApiTest {

	private static final String PASSWORD = "Secret1!";
	private static final byte[] MINIMAL_PNG =
			new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D, 'I', 'H', 'D', 'R'};

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	private static String uniqueEmail(String prefix) {
		return prefix + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12) + "@test.local";
	}

	private static long uniqueCi() {
		return 3_000_000L + Math.abs(UUID.randomUUID().getMostSignificantBits() % 5_000_000L);
	}

	@Test
	void registerCliente_weakPassword_returns400() throws Exception {
		CreateClienteRequest request = sampleRequest(uniqueEmail("weak"), 1234567L);
		mockMvc.perform(post("/clientes")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new CreateClienteRequest(
										request.email(),
										"weak",
										request.nombre(),
										request.apellido(),
										request.ci(),
										request.direccion(),
										request.fechaNacimiento()))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Validación fallida"));
	}

	@Test
	void registerCliente_duplicateEmail_returns409() throws Exception {
		String email = uniqueEmail("dup");
		registerCliente(email, uniqueCi());
		mockMvc.perform(post("/clientes")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(sampleRequest(email, uniqueCi()))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("El email ya existe"));
	}

	@Test
	void registerCliente_duplicateCi_returns409() throws Exception {
		long ci = uniqueCi();
		registerCliente(uniqueEmail("ci1"), ci);
		mockMvc.perform(post("/clientes")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(sampleRequest(uniqueEmail("ci2"), ci))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("La cédula ya existe"));
	}

	@Test
	void login_wrongPassword_returns401() throws Exception {
		String email = uniqueEmail("bob");
		registerCliente(email, uniqueCi());
		mockMvc.perform(post("/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new LoginRequest(email, "wrong-pass"))))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.title").value("Credenciales inválidas"));
	}

	@Test
	void login_blockedCliente_returns403() throws Exception {
		String email = uniqueEmail("blocked");
		registerCliente(email, uniqueCi());
		String token = loginReturnAccessToken(email, PASSWORD);
		mockMvc.perform(delete("/clientes/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isNoContent());
		mockMvc.perform(post("/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new LoginRequest(email, PASSWORD))))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.title").value("Cuenta bloqueada"));
	}

	@Test
	void getClienteById_notOwner_returns403() throws Exception {
		String emailA = uniqueEmail("owner");
		String emailB = uniqueEmail("other");
		String idA = objectMapper
				.readTree(mockMvc.perform(post("/clientes")
								.contentType(MediaType.APPLICATION_JSON)
								.content(objectMapper.writeValueAsString(sampleRequest(emailA, uniqueCi()))))
						.andExpect(status().isCreated())
						.andReturn()
						.getResponse()
						.getContentAsString())
				.get("id")
				.asText();
		registerCliente(emailB, uniqueCi());
		String tokenB = loginReturnAccessToken(emailB, PASSWORD);
		mockMvc.perform(get("/clientes/" + idA).header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.title").value("Prohibido"));
	}

	@Test
	void getCurrentCliente_returnsAuthenticatedCliente() throws Exception {
		String email = uniqueEmail("me");
		registerCliente(email, uniqueCi());
		String token = loginReturnAccessToken(email, PASSWORD);
		mockMvc.perform(get("/clientes/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(email));
	}

	@Test
	void getAllClientes_requiresJwt() throws Exception {
		mockMvc.perform(get("/clientes")).andExpect(status().isUnauthorized());
	}

	@Test
	void updateAndBlockCliente_ownerSucceeds() throws Exception {
		String email = uniqueEmail("crud");
		registerCliente(email, uniqueCi());
		String token = loginReturnAccessToken(email, PASSWORD);

		mockMvc.perform(put("/clientes/yo")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new UpdateClienteRequest("NewPass2#", "Pedro", null, null, null))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nombre").value("Pedro"));

		mockMvc.perform(delete("/clientes/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isNoContent());
	}

	@Test
	void uploadFoto_invalidType_returns400() throws Exception {
		String email = uniqueEmail("foto");
		registerCliente(email, uniqueCi());
		String token = loginReturnAccessToken(email, PASSWORD);
		var file = new MockMultipartFile("foto", "doc.txt", "text/plain", "hola".getBytes());
		mockMvc.perform(multipart("/clientes/yo/foto")
						.file(file)
						.with(req -> {
							req.setMethod("PUT");
							return req;
						})
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Imagen inválida"));
	}

	@Test
	void uploadFoto_validPng_setsFotoPathAndYoUrl() throws Exception {
		String email = uniqueEmail("fotook");
		registerCliente(email, uniqueCi());
		String token = loginReturnAccessToken(email, PASSWORD);
		String id = fetchCurrentClienteId(token);
		var file = new MockMultipartFile("foto", "foto.png", "image/png", MINIMAL_PNG);
		mockMvc.perform(multipart("/clientes/yo/foto")
						.file(file)
						.with(req -> {
							req.setMethod("PUT");
							return req;
						})
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.fotoPath").value("avatars/clientes/" + id + ".png"))
				.andExpect(jsonPath("$.fotoUrl").value("/clientes/yo/foto"));

		mockMvc.perform(get("/clientes/yo/foto").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk());
	}

	@Test
	void getCurrentCliente_withoutToken_returns401() throws Exception {
		mockMvc.perform(get("/clientes/yo")).andExpect(status().isUnauthorized());
	}

	@Test
	void getAllClientes_clienteToken_returns403() throws Exception {
		String email = uniqueEmail("list");
		registerCliente(email, uniqueCi());
		String token = loginReturnAccessToken(email, PASSWORD);
		mockMvc.perform(get("/clientes").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.title").value("Prohibido"));
	}

	private CreateClienteRequest sampleRequest(String email, long ci) {
		return new CreateClienteRequest(
				email,
				PASSWORD,
				"María",
				"García",
				ci,
				new DireccionRequest(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 1234, 501),
				LocalDate.of(1990, 5, 15));
	}

	private void registerCliente(String email, long ci) throws Exception {
		mockMvc.perform(post("/clientes")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(sampleRequest(email, ci))))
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

	private String fetchCurrentClienteId(String token) throws Exception {
		return objectMapper
				.readTree(mockMvc.perform(get("/clientes/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
						.andReturn()
						.getResponse()
						.getContentAsString())
				.get("id")
				.asText();
	}
}
