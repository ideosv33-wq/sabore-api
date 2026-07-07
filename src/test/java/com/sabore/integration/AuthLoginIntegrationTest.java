/*
 * Tests HTTP de login de cliente (POST /login), local (POST /login-local) y verificación de cuenta (POST /verificar-usuario).
 */
package com.sabore.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.enums.EstadoUsuario;
import com.sabore.auth.JwtService;
import com.sabore.usuario.CodigoActivacionRepository;
import com.sabore.usuario.CodigoVerificacion;
import com.sabore.usuario.NotificacionService;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;
import com.sabore.support.ClienteBuilder;
import com.sabore.support.LocalBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthLoginIntegrationTest {

	private static final String PASSWORD = "Secret1!";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private CodigoActivacionRepository codigoActivacionRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtService jwtService;

	@MockitoBean
	private NotificacionService notificacionService;

	@Test
	void login_clienteValido_returns200YToken() throws Exception {
		Cliente cliente = persistCliente(PASSWORD, true, EstadoUsuario.HABILITADO);

		mockMvc.perform(post("/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginBody(cliente.getEmail(), PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.usuario.email").value(cliente.getEmail()))
				.andExpect(jsonPath("$.usuario.rol").value("CLIENTE"));
	}

	@Test
	void login_clientePasswordIncorrecta_returns401() throws Exception {
		Cliente cliente = persistCliente(PASSWORD, true, EstadoUsuario.HABILITADO);

		mockMvc.perform(post("/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginBody(cliente.getEmail(), "OtraMala1!")))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void login_clienteInexistente_returns401() throws Exception {
		mockMvc.perform(post("/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginBody("no-existe@test.com", PASSWORD)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void login_clienteNoVerificado_returns409() throws Exception {
		Cliente cliente = persistCliente(PASSWORD, false, EstadoUsuario.HABILITADO);

		mockMvc.perform(post("/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginBody(cliente.getEmail(), PASSWORD)))
				.andExpect(status().isConflict());
	}

	@Test
	void login_clienteBloqueado_returns403() throws Exception {
		Cliente cliente = persistCliente(PASSWORD, true, EstadoUsuario.BLOQUEADO);

		mockMvc.perform(post("/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginBody(cliente.getEmail(), PASSWORD)))
				.andExpect(status().isForbidden());
	}

	@Test
	void loginLocal_valido_returns200YToken() throws Exception {
		Local local = persistLocal(PASSWORD, EstadoUsuario.HABILITADO);

		mockMvc.perform(post("/login-local")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginBody(local.getEmail(), PASSWORD)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.usuario.email").value(local.getEmail()))
				.andExpect(jsonPath("$.usuario.rol").value("LOCAL"));
	}

	@Test
	void loginLocal_passwordIncorrecta_returns401() throws Exception {
		Local local = persistLocal(PASSWORD, EstadoUsuario.HABILITADO);

		mockMvc.perform(post("/login-local")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginBody(local.getEmail(), "OtraMala1!")))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void loginLocal_bloqueado_returns403() throws Exception {
		Local local = persistLocal(PASSWORD, EstadoUsuario.BLOQUEADO);

		mockMvc.perform(post("/login-local")
						.contentType(MediaType.APPLICATION_JSON)
						.content(loginBody(local.getEmail(), PASSWORD)))
				.andExpect(status().isForbidden());
	}

	@Test
	void verificarUsuario_codigoValido_verificaClienteYDevuelveToken() throws Exception {
		Cliente cliente = persistCliente(PASSWORD, false, EstadoUsuario.HABILITADO);
		CodigoVerificacion codigo = new CodigoVerificacion();
		codigo.setUsuario(cliente);
		codigoActivacionRepository.save(codigo);

		mockMvc.perform(post("/verificar-usuario")
						.contentType(MediaType.APPLICATION_JSON)
						.content(verificarBody(cliente.getEmail(), codigo.getCodigo())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.tokenType").value("Bearer"));

		Cliente recargado = clienteRepository.findById(cliente.getId()).orElseThrow();
		assertThat(recargado.isVerificado()).isTrue();
	}

	@Test
	void verificarUsuario_codigoInexistente_returns409() throws Exception {
		Cliente cliente = persistCliente(PASSWORD, false, EstadoUsuario.HABILITADO);

		mockMvc.perform(post("/verificar-usuario")
						.contentType(MediaType.APPLICATION_JSON)
						.content(verificarBody(cliente.getEmail(), "000000")))
				.andExpect(status().isConflict());
	}

	@Test
	void verificarUsuario_codigoExpirado_returns409() throws Exception {
		Cliente cliente = persistCliente(PASSWORD, false, EstadoUsuario.HABILITADO);
		CodigoVerificacion codigo = new CodigoVerificacion();
		codigo.setUsuario(cliente);
		ReflectionTestUtils.setField(codigo, "expiracion", Instant.now().minus(Duration.ofMinutes(1)));
		codigoActivacionRepository.save(codigo);

		mockMvc.perform(post("/verificar-usuario")
						.contentType(MediaType.APPLICATION_JSON)
						.content(verificarBody(cliente.getEmail(), codigo.getCodigo())))
				.andExpect(status().isConflict());
	}

	private Cliente persistCliente(String rawPassword, boolean verificado, EstadoUsuario estado) {
		Cliente cliente = ClienteBuilder.unCliente().verificado(verificado).build();
		cliente.setPasswordHash(passwordEncoder.encode(rawPassword));
		cliente.setEstado(estado);
		return clienteRepository.save(cliente);
	}

	private Local persistLocal(String rawPassword, EstadoUsuario estado) {
		Local local = LocalBuilder.unLocal().build();
		local.setPasswordHash(passwordEncoder.encode(rawPassword));
		local.setEstado(estado);
		return localRepository.save(local);
	}

	private static String loginBody(String email, String password) {
		return "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password);
	}

	private static String verificarBody(String email, String codigo) {
		return "{\"email\":\"%s\",\"codigo\":\"%s\"}".formatted(email, codigo);
	}
}
