/*
 * Tests HTTP del bloqueo operativo de locales con EstadoLocal.BLOQUEADO.
 */
package com.sabore.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;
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
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoSolicitud;
import com.sabore.enums.MetodoPago;
import com.sabore.solicitud.Solicitud;
import com.sabore.solicitud.SolicitudRepository;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LocalBloqueadoIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private SolicitudRepository solicitudRepository;

	@Autowired
	private JwtService jwtService;

	@Test
	void localBloqueado_soloPuedeConsultarEstadoSolicitud() throws Exception {
		Solicitud solicitud = persistSolicitud(EstadoLocal.BLOQUEADO, EstadoSolicitud.PENDIENTE);
		String token = jwtService.generateToken(solicitud.getLocal().getEmail());

		mockMvc.perform(get("/locales/yo/solicitud").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estado").value("PENDIENTE"));

		mockMvc.perform(get("/locales/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.title").value("Local no habilitado"));

		mockMvc.perform(get("/categorias").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.title").value("Local no habilitado"));
	}

	@Test
	void localHabilitado_puedeAccederAlPerfilYEstadoSolicitud() throws Exception {
		Solicitud solicitud = persistSolicitud(EstadoLocal.HABILITADO, EstadoSolicitud.APROBADO);
		String token = jwtService.generateToken(solicitud.getLocal().getEmail());

		mockMvc.perform(get("/locales/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estaHabilitado").value("HABILITADO"));

		mockMvc.perform(get("/locales/yo/solicitud").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estado").value("APROBADO"));
	}

	private Solicitud persistSolicitud(EstadoLocal habilitado, EstadoSolicitud estadoSolicitud) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		Local local = new Local(
				"local-bloqueado-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"LocalBloqueado",
				direccion,
				"Razon Social Test",
				rut,
				"BROU",
				"87654321",
				Set.of(MetodoPago.EFECTIVO),
				5,
				10f);
		local.setEstaHabilitado(habilitado);
		local.setEstaDisponible(DisponibilidadLocal.NO_DISPONIBLE);
		local = localRepository.save(local);
		Solicitud solicitud = new Solicitud(local, "Descripcion de prueba");
		solicitud.setEstado(estadoSolicitud);
		return solicitudRepository.save(solicitud);
	}
}
