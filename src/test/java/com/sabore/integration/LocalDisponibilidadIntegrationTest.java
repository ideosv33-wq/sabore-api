/*
 * Tests HTTP de disponibilidad operativa del local autenticado (CU-L3).
 */
package com.sabore.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.model.Direccion;
import com.sabore.model.Local;
import com.sabore.model.enums.Departamento;
import com.sabore.model.enums.DisponibilidadLocal;
import com.sabore.model.enums.EstadoLocal;
import com.sabore.model.enums.MetodoPago;
import com.sabore.repository.LocalRepository;
import com.sabore.service.JwtService;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LocalDisponibilidadIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private JwtService jwtService;

	@Test
	void getLocalesYo_returnsEstaDisponible() throws Exception {
		Local local = persistLocal(EstadoLocal.HABILITADO, DisponibilidadLocal.NO_DISPONIBLE);
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estaDisponible").value("NO_DISPONIBLE"));
	}

	@Test
	void putActivar_returnsDisponible() throws Exception {
		Local local = persistLocal(EstadoLocal.HABILITADO, DisponibilidadLocal.NO_DISPONIBLE);
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(put("/locales/yo/disponibilidad/activar")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estaDisponible").value("DISPONIBLE"));
	}

	@Test
	void putActivar_whenLocalBlocked_returnsForbidden() throws Exception {
		Local local = persistLocal(EstadoLocal.BLOQUEADO, DisponibilidadLocal.NO_DISPONIBLE);
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(put("/locales/yo/disponibilidad/activar")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.title").value("Local no habilitado"));
	}

	private Local persistLocal(EstadoLocal habilitado, DisponibilidadLocal disponible) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		Local local = new Local(
				"local-http-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"LocalHttp",
				direccion,
				"Razon Social Http",
				rut,
				"BROU",
				"87654321",
				Set.of(MetodoPago.EFECTIVO),
				5,
				10f);
		local.setEstaHabilitado(habilitado);
		local.setEstaDisponible(disponible);
		return localRepository.save(local);
	}
}
