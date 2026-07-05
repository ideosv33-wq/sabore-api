/*
 * Tests de seguridad de los endpoints de Actuator: /actuator/health es público (lo consume
 * el healthcheck de Docker); el resto (/actuator/info, ...) sólo es accesible con rol ADMINISTRADOR.
 */
package com.sabore.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.auth.JwtService;
import com.sabore.enums.Departamento;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.administrador.Administrador;
import com.sabore.usuario.administrador.AdministradorRepository;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ActuatorSecurityIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private AdministradorRepository administradorRepository;

	@Test
	void health_sinToken_returnsOkYSoloEstado() throws Exception {
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"))
				// show-details=never: no debe filtrar componentes internos (db, disk, ...).
				.andExpect(jsonPath("$.components").doesNotExist());
	}

	@Test
	void info_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(get("/actuator/info"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void info_conTokenCliente_returnsForbidden() throws Exception {
		Cliente cliente = persistCliente();
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/actuator/info")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void info_conTokenAdministrador_returnsOk() throws Exception {
		Administrador admin = persistAdministrador();
		String token = jwtService.generateToken(admin.getEmail());

		mockMvc.perform(get("/actuator/info")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk());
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

	private Administrador persistAdministrador() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		Administrador admin = new Administrador(
				"admin-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy");
		return administradorRepository.save(admin);
	}
}
