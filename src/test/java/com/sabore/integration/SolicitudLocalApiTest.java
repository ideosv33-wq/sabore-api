/*
 * Tests de integración de solicitudes de alta de locales y revisión por administrador.
 */
package com.sabore.integration;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sabore.dto.auth.LoginRequest;
import com.sabore.dto.cliente.CreateClienteRequest;
import com.sabore.dto.cliente.DireccionRequest;
import com.sabore.model.enums.Departamento;
import com.sabore.model.enums.EstadoSolicitud;
import com.sabore.model.enums.MetodoPago;
import com.sabore.dto.solicitud.CreateSolicitudLocalRequest;
import com.sabore.dto.solicitud.ReviewSolicitudRequest;
import java.time.LocalDate;

import com.sabore.service.NotificacionContrasenaPort;

@SpringBootTest
@AutoConfigureMockMvc
@Import(SolicitudLocalApiTest.CapturingNotifierConfig.class)
class SolicitudLocalApiTest {

	private static final String ADMIN_EMAIL = "admin@sabore.com";
	private static final String ADMIN_PASSWORD = "sabore";
	private static final byte[] MINIMAL_PNG =
			new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D, 'I', 'H', 'D', 'R'};

	static final AtomicReference<String> lastTemporaryPassword = new AtomicReference<>();

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@BeforeEach
	void resetCapturedPassword() {
		lastTemporaryPassword.set(null);
	}

	@Test
	void submitSolicitud_success_loginAndViewStatus() throws Exception {
		String email = uniqueEmail("local");
		String rut = uniqueRut();
		long solicitudId = submitSolicitud(email, rut);

		String password = lastTemporaryPassword.get();
		String token = loginReturnAccessToken(email, password);

		mockMvc.perform(get("/locales/yo/solicitud").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(solicitudId))
				.andExpect(jsonPath("$.estado").value("PENDIENTE"))
				.andExpect(jsonPath("$.estaHabilitado").value("BLOQUEADO"));
	}

	@Test
	void submitSolicitud_duplicateEmail_returns409() throws Exception {
		String email = uniqueEmail("dup");
		String rut1 = uniqueRut();
		submitSolicitud(email, rut1);
		mockMvc.perform(buildSubmitMultipart(email, uniqueRut(), sampleRequest(email, uniqueRut())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("El email ya existe"));
	}

	@Test
	void submitSolicitud_duplicateRut_returns409() throws Exception {
		String rut = uniqueRut();
		submitSolicitud(uniqueEmail("r1"), rut);
		mockMvc.perform(buildSubmitMultipart(uniqueEmail("r2"), rut, sampleRequest(uniqueEmail("r2"), rut)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("El RUT ya existe"));
	}

	@Test
	void submitSolicitud_withoutImages_returns400() throws Exception {
		String email = uniqueEmail("noimg");
		CreateSolicitudLocalRequest datos = sampleRequest(email, uniqueRut());
		MockMultipartFile datosPart = datosPart(datos);
		mockMvc.perform(multipart("/locales/solicitudes").file(datosPart))
				.andExpect(status().isBadRequest());
	}

	@Test
	void adminReview_approve_enablesLocal() throws Exception {
		String email = uniqueEmail("approve");
		long solicitudId = submitSolicitud(email, uniqueRut());
		String adminToken = loginReturnAccessToken(ADMIN_EMAIL, ADMIN_PASSWORD);

		mockMvc.perform(put("/locales/solicitudes/" + solicitudId + "/revision")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new ReviewSolicitudRequest(EstadoSolicitud.APROBADO))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estado").value("APROBADO"))
				.andExpect(jsonPath("$.estaHabilitado").value("HABILITADO"));
	}

	@Test
	void listSolicitudes_clienteForbidden_returns403() throws Exception {
		String email = uniqueEmail("client");
		registerCliente(email);
		String token = loginReturnAccessToken(email, "Secret1!");
		mockMvc.perform(get("/locales/solicitudes").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.title").value("Prohibido"));
	}

	@Test
	void reviewSolicitud_alreadyResolved_returns409() throws Exception {
		String email = uniqueEmail("resolved");
		long solicitudId = submitSolicitud(email, uniqueRut());
		String adminToken = loginReturnAccessToken(ADMIN_EMAIL, ADMIN_PASSWORD);
		putReview(adminToken, solicitudId, EstadoSolicitud.RECHAZADO);
		mockMvc.perform(put("/locales/solicitudes/" + solicitudId + "/revision")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(
								new ReviewSolicitudRequest(EstadoSolicitud.APROBADO))))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("Solicitud ya resuelta"));
	}

	private long submitSolicitud(String email, String rut) throws Exception {
		String body = mockMvc.perform(buildSubmitMultipart(email, rut, sampleRequest(email, rut)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.estado").value("PENDIENTE"))
				.andReturn()
				.getResponse()
				.getContentAsString();
		return objectMapper.readTree(body).get("id").asLong();
	}

	private org.springframework.test.web.servlet.RequestBuilder buildSubmitMultipart(
			String email, String rut, CreateSolicitudLocalRequest datos) throws Exception {
		MockMultipartFile datosPart = datosPart(datos);
		MockMultipartFile imagen = new MockMultipartFile(
				"imagenes", "foto.png", "image/png", MINIMAL_PNG);
		return multipart("/locales/solicitudes").file(datosPart).file(imagen);
	}

	private MockMultipartFile datosPart(CreateSolicitudLocalRequest datos) throws Exception {
		return new MockMultipartFile(
				"datos",
				"datos",
				MediaType.APPLICATION_JSON_VALUE,
				objectMapper.writeValueAsBytes(datos));
	}

	private CreateSolicitudLocalRequest sampleRequest(String email, String rut) {
		return new CreateSolicitudLocalRequest(
				email,
				"Pizzeria Roma",
				new DireccionRequest(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 1234, 501),
				"Pizzeria Roma SRL",
				rut,
				"BROU",
				"1234567890",
				List.of(MetodoPago.EFECTIVO, MetodoPago.DEBITO),
				5,
				25.5f,
				"Local de pizzas en el centro");
	}

	private void putReview(String adminToken, long solicitudId, EstadoSolicitud estado) throws Exception {
		mockMvc.perform(put("/locales/solicitudes/" + solicitudId + "/revision")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new ReviewSolicitudRequest(estado))))
				.andExpect(status().isOk());
	}

	private void registerCliente(String email) throws Exception {
		mockMvc.perform(post("/clientes")
						.contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(new CreateClienteRequest(
								email,
								"Secret1!",
								"María",
								"García",
								3_000_000L + Math.abs(UUID.randomUUID().getMostSignificantBits() % 5_000_000L),
								new DireccionRequest(
										Departamento.MONTEVIDEO, "Centro", "18 de Julio", 1234, 501),
								LocalDate.of(1990, 5, 15)))))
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

	private static String uniqueEmail(String prefix) {
		return prefix + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12) + "@test.local";
	}

	private static String uniqueRut() {
		long n = Math.abs(UUID.randomUUID().getMostSignificantBits() % 1_000_000_000_000L);
		return String.format("%012d", n);
	}

	@TestConfiguration
	static class CapturingNotifierConfig {

		@Bean
		@Primary
		NotificacionContrasenaPort capturingNotificacionContrasenaPort() {
			return (email, contrasena) -> lastTemporaryPassword.set(contrasena);
		}
	}
}
