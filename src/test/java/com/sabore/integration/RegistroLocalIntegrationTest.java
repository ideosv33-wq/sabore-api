/*
 * Tests HTTP del registro unificado de local con solicitud de habilitación.
 */
package com.sabore.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoSolicitud;
import com.sabore.solicitud.SolicitudRepository;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.NotificacionService;
import com.sabore.usuario.RoutingAPIsService;
import com.sabore.usuario.local.LocalRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RegistroLocalIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private SolicitudRepository solicitudRepository;

	@MockitoBean
	private RoutingAPIsService routingAPIsService;

	@MockitoBean
	private NotificacionService notificacionService;

	@BeforeEach
	void stubRouting() {
		doNothing().when(routingAPIsService).validarDireccion(any(Direccion.class));
		org.mockito.Mockito.when(routingAPIsService.geocodificar(any(Direccion.class)))
				.thenReturn(new RoutingAPIsService.Coordenada(-34.9, -56.1, "Centro"));
	}

	@Test
	void registrarLocal_creaLocalYSolicitudPendiente() throws Exception {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "registro-local-" + suffix + "@test.com";
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);

		String json = """
				{
				  "email": "%s",
				  "password": "NuevaPass2#",
				  "nombre": "PizzeriaTest",
				  "direccion": {
				    "departamento": "MONTEVIDEO",
				    "localidad": "Centro",
				    "calle": "18 de Julio",
				    "numero": 100,
				    "apto": 1
				  },
				  "razonSocial": "Pizzeria Test SRL",
				  "rut": "%s",
				  "nombreBanco": "BROU",
				  "cuentaBancaria": "1234567890",
				  "metodosDePago": ["EFECTIVO"],
				  "rangoKM": 5,
				  "precioKM": 25.5,
				  "descripcion": "Pizzas artesanales de prueba"
				}
				""".formatted(email, rut);

		MockMultipartFile datos = new MockMultipartFile(
				"datos",
				"datos.json",
				MediaType.APPLICATION_JSON_VALUE,
				json.getBytes(StandardCharsets.UTF_8));

		mockMvc.perform(multipart("/registrar-local").file(datos))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.mensaje").value("Solicitud de registro creada con exito."));

		var local = localRepository.findByEmail(email).orElseThrow();
		assertThat(local.getEstaHabilitado()).isEqualTo(EstadoLocal.BLOQUEADO);

		var solicitud = solicitudRepository.findByLocalId(local.getId()).orElseThrow();
		assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.PENDIENTE);
		assertThat(solicitud.getDescripcion()).isEqualTo("Pizzas artesanales de prueba");

		verify(notificacionService).notifyCreacionSolicitud(email);
	}
}
