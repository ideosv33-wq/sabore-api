/*
 * Tests de integración de los módulos usuarios y autenticación: registro, login, JWT, propiedad y CRUD.
 */
package com.sabore.users;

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
import com.sabore.users.dto.CreateUserRequest;
import com.sabore.users.dto.UpdateUserRequest;

@SpringBootTest
@AutoConfigureMockMvc
class UserAndAuthApiTest {

	private static final String PASSWORD = "password12";

	private static String uniqueUser(String prefix) {
		return prefix + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
	}

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private JwtService jwtService;

	@Test
	void register_duplicateUsername_returns409() throws Exception {
		String user = uniqueUser("dup");
		register(user);
		mockMvc.perform(post("/api/v1/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new CreateUserRequest(user, PASSWORD))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("El nombre de usuario ya existe"));
	}

	@Test
	void login_wrongPassword_returns401() throws Exception {
		String user = uniqueUser("bob");
		register(user);
		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new LoginRequest(user, "wrong-pass"))))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.title").value("Credenciales inválidas"));
	}

	@Test
	void getUserById_notOwner_returns403() throws Exception {
		String userA = uniqueUser("owner");
		String userB = uniqueUser("other");
		String idA = objectMapper
				.readTree(mockMvc.perform(post("/api/v1/users")
								.contentType(MediaType.APPLICATION_JSON)
								.content(objectMapper.writeValueAsString(new CreateUserRequest(userA, PASSWORD))))
						.andExpect(status().isCreated())
						.andReturn()
						.getResponse()
						.getContentAsString())
				.get("id")
				.asText();
		register(userB);

		String tokenB = loginReturnAccessToken(userB, PASSWORD);
		mockMvc.perform(get("/api/v1/users/" + idA).header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.title").value("Prohibido"));
	}

	@Test
	void usersMe_returnsCurrentUser() throws Exception {
		String user = uniqueUser("me");
		register(user);
		String token = loginReturnAccessToken(user, PASSWORD);
		mockMvc.perform(get("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value(user));
	}

	@Test
	void listUsers_requiresJwt() throws Exception {
		mockMvc.perform(get("/api/v1/users")).andExpect(status().isUnauthorized());
	}

	@Test
	void updateAndDelete_ownerSucceeds() throws Exception {
		String user = uniqueUser("crud");
		register(user);
		String token = loginReturnAccessToken(user, PASSWORD);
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
						.content(objectMapper.writeValueAsString(new UpdateUserRequest(null, "newpassword12"))))
				.andExpect(status().isOk());

		mockMvc.perform(delete("/api/v1/users/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isNoContent());
	}

	@Test
	void usersMe_withoutToken_returns401() throws Exception {
		mockMvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
	}

	@Test
	void listUsers_withJwtFromService_stillWorks() throws Exception {
		String token = jwtService.generateToken("legacy-subject");
		mockMvc.perform(get("/api/v1/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk());
	}

	private void register(String username) throws Exception {
		mockMvc.perform(post("/api/v1/users")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new CreateUserRequest(username, PASSWORD))))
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
