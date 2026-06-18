/*
 * Tests HTTP del perfil del cliente autenticado (GET/PUT /clientes/yo).
 */
package com.sabore.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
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
class ClienteYoIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private LocalRepository localRepository;

	@Test
	void getProfile_conTokenCliente_returnsCupon() throws Exception {
		Cliente cliente = persistCliente(true);
		cliente.setCupon(75f);
		clienteRepository.save(cliente);
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/clientes/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.cupon").value(75.0))
				.andExpect(jsonPath("$.email").value(cliente.getEmail()));
	}

	@Test
	void getProfile_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(get("/clientes/yo")).andExpect(status().isUnauthorized());
	}

	@Test
	void getProfile_conTokenLocal_returnsForbidden() throws Exception {
		Local local = persistLocal();
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/clientes/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void updateProfile_conTokenCliente_actualizaNombre() throws Exception {
		Cliente cliente = persistCliente(true);
		String token = jwtService.generateToken(cliente.getEmail());
		MockMultipartFile datos = new MockMultipartFile(
				"datos",
				"datos",
				MediaType.APPLICATION_JSON_VALUE,
				"{\"nombre\":\"María\"}".getBytes(StandardCharsets.UTF_8));

		mockMvc.perform(multipart("/clientes/yo")
						.file(datos)
						.with(request -> {
							request.setMethod("PUT");
							return request;
						})
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nombre").value("María"));
	}

	@Test
	void updateProfile_sinToken_returnsUnauthorized() throws Exception {
		MockMultipartFile datos = new MockMultipartFile(
				"datos",
				"datos",
				MediaType.APPLICATION_JSON_VALUE,
				"{\"nombre\":\"María\"}".getBytes(StandardCharsets.UTF_8));

		mockMvc.perform(multipart("/clientes/yo")
						.file(datos)
						.with(request -> {
							request.setMethod("PUT");
							return request;
						}))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void updateProfile_conTokenLocal_returnsForbidden() throws Exception {
		Local local = persistLocal();
		String token = jwtService.generateToken(local.getEmail());
		MockMultipartFile datos = new MockMultipartFile(
				"datos",
				"datos",
				MediaType.APPLICATION_JSON_VALUE,
				"{\"nombre\":\"María\"}".getBytes(StandardCharsets.UTF_8));

		mockMvc.perform(multipart("/clientes/yo")
						.file(datos)
						.with(request -> {
							request.setMethod("PUT");
							return request;
						})
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	private Cliente persistCliente(boolean verificado) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		long ci = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 100_000_000L;
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		direccion.setLat(-34.9011);
		direccion.setLon(-56.1645);
		Cliente cliente = new Cliente(
				"cliente-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"Juan",
				"Pérez",
				ci,
				direccion,
				LocalDate.of(1990, 1, 1),
				verificado);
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
