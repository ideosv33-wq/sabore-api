/*
 * Tests HTTP de login de administrador (POST /login-admin).
 */
package com.sabore.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.sabore.usuario.administrador.Administrador;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.Direccion;
import com.sabore.enums.Departamento;
import com.sabore.enums.EstadoUsuario;
import com.sabore.usuario.administrador.AdministradorRepository;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.auth.JwtService;
import com.sabore.usuario.NotificacionService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthAdministradorIntegrationTest {

	private static final String PASSWORD = "Secret1!";
	private static final String NEW_PASSWORD = "Secret2!";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AdministradorRepository administradorRepository;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private JwtService jwtService;

	@MockitoBean
	private NotificacionService notificacionService;

	@Test
	void loginAdmin_withValidCredentials_returns200AndToken() throws Exception {
		String email = persistAdmin(PASSWORD, EstadoUsuario.HABILITADO, false);

		mockMvc.perform(post("/login-admin")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(email, PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.usuario.email").value(email))
				.andExpect(jsonPath("$.usuario.rol").value("ADMINISTRADOR"))
				.andExpect(jsonPath("$.usuario.debeCambiarContrasena").value(false));
	}

	@Test
	void loginAdmin_withDebeCambiarContrasena_returnsFlagTrue() throws Exception {
		String email = persistAdmin(PASSWORD, EstadoUsuario.HABILITADO, true);

		mockMvc.perform(post("/login-admin")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(email, PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.usuario.debeCambiarContrasena").value(true));
	}

	@Test
	void loginAdmin_withDebeCambiarContrasena_canStillListSolicitudes() throws Exception {
		String email = persistAdmin(PASSWORD, EstadoUsuario.HABILITADO, true);

		var loginResult = mockMvc.perform(post("/login-admin")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(email, PASSWORD)))
				.andExpect(status().isOk())
				.andReturn();

		JsonNode body = objectMapper.readTree(loginResult.getResponse().getContentAsString());
		String token = body.get("accessToken").asText();

		mockMvc.perform(get("/locales/solicitudes")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk());
	}

	@Test
	void loginAdmin_withValidToken_canListSolicitudes() throws Exception {
		String email = persistAdmin(PASSWORD, EstadoUsuario.HABILITADO, false);

		var loginResult = mockMvc.perform(post("/login-admin")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(email, PASSWORD)))
				.andExpect(status().isOk())
				.andReturn();

		JsonNode body = objectMapper.readTree(loginResult.getResponse().getContentAsString());
		String token = body.get("accessToken").asText();

		mockMvc.perform(get("/locales/solicitudes")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk());
	}

	@Test
	void loginAdmin_withClienteEmail_returns401() throws Exception {
		String email = persistCliente(PASSWORD);

		mockMvc.perform(post("/login-admin")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(email, PASSWORD)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void changePassword_clearsDebeCambiarContrasena() throws Exception {
		String email = persistAdmin(PASSWORD, EstadoUsuario.HABILITADO, true);
		String token = loginAndGetToken(email, PASSWORD);

		mockMvc.perform(put("/administradores/yo")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"password":"%s"}
								""".formatted(NEW_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.debeCambiarContrasena").value(false));

		mockMvc.perform(post("/login-admin")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(email, NEW_PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.usuario.debeCambiarContrasena").value(false));
	}

	@Test
	void changePassword_withClienteToken_returns403() throws Exception {
		String clienteEmail = persistCliente(PASSWORD);
		String clienteToken = jwtService.generateToken(clienteEmail);

		mockMvc.perform(put("/administradores/yo")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"password":"%s"}
								""".formatted(NEW_PASSWORD)))
				.andExpect(status().isForbidden());
	}

	@Test
	void loginAdmin_withBlockedAdmin_returns403() throws Exception {
		String email = persistAdmin(PASSWORD, EstadoUsuario.BLOQUEADO, false);

		mockMvc.perform(post("/login-admin")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(email, PASSWORD)))
				.andExpect(status().isForbidden());
	}

	private String loginAndGetToken(String email, String password) throws Exception {
		var loginResult = mockMvc.perform(post("/login-admin")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"%s","password":"%s"}
								""".formatted(email, password)))
				.andExpect(status().isOk())
				.andReturn();
		JsonNode body = objectMapper.readTree(loginResult.getResponse().getContentAsString());
		return body.get("accessToken").asText();
	}

	private String persistAdmin(String rawPassword, EstadoUsuario estado, boolean debeCambiarContrasena) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "admin-login-" + suffix + "@test.com";
		Administrador administrador = new Administrador(email, passwordEncoder.encode(rawPassword));
		administrador.setEstado(estado);
		administrador.setDebeCambiarContrasena(debeCambiarContrasena);
		administradorRepository.save(administrador);
		return email;
	}

	private String persistCliente(String rawPassword) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "cliente-login-" + suffix + "@test.com";
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 1234, 501);
		Cliente cliente = new Cliente(
				email,
				passwordEncoder.encode(rawPassword),
				"Ana",
				"Test",
				System.nanoTime() % 1_000_000_000L,
				direccion,
				LocalDate.of(1990, 5, 15),
				true);
		clienteRepository.save(cliente);
		return email;
	}
}
