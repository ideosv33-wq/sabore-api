/*
 * Tests HTTP del registro y borrado de token FCM del cliente autenticado
 * (POST/DELETE /clientes/yo/registrar-token): autenticación, rol, validación de token
 * vacío, caso feliz y logout.
 */
package com.sabore.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Set;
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
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.MetodoPago;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FcmIntegrationTest {

	private static final String URL = "/clientes/yo/registrar-token";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private LocalRepository localRepository;

	@Test
	void registrarToken_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(post(URL)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"abc123\"}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void registrarToken_conTokenLocal_returnsForbidden() throws Exception {
		Local local = persistLocal();
		String jwt = jwtService.generateToken(local.getEmail());

		mockMvc.perform(post(URL)
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"abc123\"}"))
				.andExpect(status().isForbidden());
	}

	@Test
	void registrarToken_tokenVacio_returnsBadRequest() throws Exception {
		Cliente cliente = persistCliente();
		String jwt = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(post(URL)
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"   \"}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void registrarToken_propio_guardaToken() throws Exception {
		Cliente cliente = persistCliente();
		String jwt = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(post(URL)
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"fcm-token-xyz\"}"))
				.andExpect(status().isOk());

		assertThat(clienteRepository.findById(cliente.getId()).orElseThrow().getFcmToken())
				.isEqualTo("fcm-token-xyz");
	}

	@Test
	void eliminarToken_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(delete(URL)).andExpect(status().isUnauthorized());
	}

	@Test
	void eliminarToken_propio_limpiaToken() throws Exception {
		Cliente cliente = persistCliente();
		cliente.setFcmToken("fcm-token-previo");
		clienteRepository.save(cliente);
		String jwt = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(delete(URL)
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt))
				.andExpect(status().isOk());

		assertThat(clienteRepository.findById(cliente.getId()).orElseThrow().getFcmToken()).isNull();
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

	private Local persistLocal() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "Rivera", 200, 2);
		direccion.setLat(-34.9011);
		direccion.setLon(-56.1645);
		Local local = new Local(
				"local-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"LocalTest",
				direccion,
				"Razon Social Test",
				rut,
				"BROU",
				"12345678",
				Set.of(MetodoPago.EFECTIVO),
				5,
				10f);
		local.setEstaHabilitado(EstadoLocal.HABILITADO);
		local.setEstaDisponible(DisponibilidadLocal.DISPONIBLE);
		return localRepository.save(local);
	}
}
