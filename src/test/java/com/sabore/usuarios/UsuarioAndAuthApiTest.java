/*
 * Tests de integración de los módulos usuarios y autenticación: registro, login, JWT, propiedad y CRUD.
 */
package com.sabore.usuarios;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.sabore.auth.dto.LoginRequest;
import com.sabore.security.JwtService;
import com.sabore.usuarios.dto.CreateUsuarioRequest;
import com.sabore.usuarios.dto.UpdateUsuarioRequest;

@SpringBootTest
@AutoConfigureMockMvc
class UsuarioAndAuthApiTest {

	private static final String PASSWORD = "password12";

	private static String uniqueUsername(String prefix) {
		return prefix + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
	}

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private JwtService jwtService;

	@Test
	void registerUsuario_duplicateUsername_returns409() throws Exception {
		String username = uniqueUsername("dup");
		registerUsuario(username);
		mockMvc.perform(post("/api/v1/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new CreateUsuarioRequest(username, PASSWORD))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("El nombre de usuario ya existe"));
	}

	@Test
	void login_wrongPassword_returns401() throws Exception {
		String username = uniqueUsername("bob");
		registerUsuario(username);
		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new LoginRequest(username, "wrong-pass"))))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.title").value("Credenciales inválidas"));
	}

	@Test
	void getUsuarioById_notOwner_returns403() throws Exception {
		String usernameA = uniqueUsername("owner");
		String usernameB = uniqueUsername("other");
		String idA = objectMapper
				.readTree(mockMvc.perform(post("/api/v1/users")
								.contentType(MediaType.APPLICATION_JSON)
								.content(objectMapper.writeValueAsString(new CreateUsuarioRequest(usernameA, PASSWORD))))
						.andExpect(status().isCreated())
						.andReturn()
						.getResponse()
						.getContentAsString())
				.get("id")
				.asText();
		registerUsuario(usernameB);

		String tokenB = loginReturnAccessToken(usernameB, PASSWORD);
		mockMvc.perform(get("/api/v1/users/" + idA).header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.title").value("Prohibido"));
	}

	@Test
	void getCurrentUsuario_returnsAuthenticatedUsuario() throws Exception {
		String username = uniqueUsername("me");
		registerUsuario(username);
		String token = loginReturnAccessToken(username, PASSWORD);
		mockMvc.perform(get("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value(username));
	}

	@Test
	void getAllUsuarios_requiresJwt() throws Exception {
		mockMvc.perform(get("/api/v1/users")).andExpect(status().isUnauthorized());
	}

	@Test
	void updateAndDeleteUsuario_ownerSucceeds() throws Exception {
		String username = uniqueUsername("crud");
		registerUsuario(username);
		String token = loginReturnAccessToken(username, PASSWORD);
		String id = objectMapper
				.readTree(mockMvc.perform(get("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
						.andReturn()
						.getResponse()
						.getContentAsString())
				.get("id")
				.asText();

		mockMvc.perform(put("/api/v1/users/" + id)
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new UpdateUsuarioRequest(null, "newpassword12"))))
				.andExpect(status().isOk());

		mockMvc.perform(delete("/api/v1/users/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isNoContent());
	}

	@Test
	void getCurrentUsuario_withoutToken_returns401() throws Exception {
		mockMvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
	}

	@Test
	void getAllUsuarios_withJwtFromService_stillWorks() throws Exception {
		String token = jwtService.generateToken("legacy-subject");
		mockMvc.perform(get("/api/v1/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk());
	}

	private void registerUsuario(String username) throws Exception {
		mockMvc.perform(post("/api/v1/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new CreateUsuarioRequest(username, PASSWORD))))
				.andExpect(status().isCreated());
	}

	private String loginReturnAccessToken(String username, String password) throws Exception {
		String body = mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new LoginRequest(username, password))))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		return objectMapper.readTree(body).get("accessToken").asText();
	}
}
