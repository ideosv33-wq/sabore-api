/*
 * Tests HTTP de gestión de solicitudes por administrador (CU-A1).
 */
package com.sabore.integration;

import static org.assertj.core.api.Assertions.assertThat;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.usuario.administrador.Administrador;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.local.Local;
import com.sabore.solicitud.Solicitud;
import com.sabore.solicitud.SolicitudImagen;
import com.sabore.enums.Departamento;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoSolicitud;
import com.sabore.enums.MetodoPago;
import com.sabore.usuario.administrador.AdministradorRepository;
import com.sabore.usuario.local.LocalRepository;
import com.sabore.solicitud.SolicitudRepository;
import com.sabore.solicitud.AlmacenamientoImagenSolicitudService;
import com.sabore.auth.JwtService;
import com.sabore.usuario.NotificacionService;

import static org.mockito.Mockito.verify;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SolicitudAdministradorIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private SolicitudRepository solicitudRepository;

	@Autowired
	private AdministradorRepository administradorRepository;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private AlmacenamientoImagenSolicitudService almacenamientoImagenSolicitudService;

	@MockitoBean
	private NotificacionService notificacionService;

	@Test
	void listSolicitudes_withAdminToken_returnsItem() throws Exception {
		Solicitud solicitud = persistSolicitudPendiente();
		String adminToken = adminToken();

		mockMvc.perform(get("/locales/solicitudes")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(solicitud.getId()))
				.andExpect(jsonPath("$[0].estado").value("PENDIENTE"))
				.andExpect(jsonPath("$[0].nombre").value("LocalSolicitud"))
				.andExpect(jsonPath("$[0].email").value(solicitud.getLocal().getEmail()));
	}

	@Test
	void listSolicitudes_sinEstado_returnsTodas() throws Exception {
		persistSolicitudPendiente();
		persistSolicitudConEstado(EstadoSolicitud.APROBADO);
		String adminToken = adminToken();

		mockMvc.perform(get("/locales/solicitudes")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2));
	}

	@Test
	void listSolicitudes_conEstado_filtraPorEstado() throws Exception {
		Solicitud pendiente = persistSolicitudPendiente();
		persistSolicitudConEstado(EstadoSolicitud.APROBADO);
		String adminToken = adminToken();

		mockMvc.perform(get("/locales/solicitudes?estado=PENDIENTE")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(pendiente.getId()))
				.andExpect(jsonPath("$[0].estado").value("PENDIENTE"));
	}

	@Test
	void getSolicitudById_withAdminToken_returnsFullDetail() throws Exception {
		Solicitud solicitud = persistSolicitudPendiente();
		String adminToken = adminToken();

		mockMvc.perform(get("/locales/solicitudes/" + solicitud.getId())
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(solicitud.getId()))
				.andExpect(jsonPath("$.descripcion").value("Descripcion gastronomica de prueba"))
				.andExpect(jsonPath("$.rut").value(solicitud.getLocal().getRut()))
				.andExpect(jsonPath("$.metodosDePago[0]").value("EFECTIVO"))
				.andExpect(jsonPath("$.rangoKM").value(5))
				.andExpect(jsonPath("$.precioKM").value(10.0))
				.andExpect(jsonPath("$.estaHabilitado").value("BLOQUEADO"));
	}

	@Test
	void getSolicitudById_whenNotFound_returns404() throws Exception {
		String adminToken = adminToken();

		mockMvc.perform(get("/locales/solicitudes/999999")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Solicitud no encontrada"));
	}

	@Test
	void listSolicitudes_withoutToken_returns401() throws Exception {
		mockMvc.perform(get("/locales/solicitudes")).andExpect(status().isUnauthorized());
	}

	@Test
	void approveSolicitud_updatesEstadoAndHabilitaLocal() throws Exception {
		Solicitud solicitud = persistSolicitudPendiente();
		String adminToken = adminToken();

		mockMvc.perform(put("/locales/solicitudes/" + solicitud.getId() + "/aprobar")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estado").value("APROBADO"))
				.andExpect(jsonPath("$.estaHabilitado").value("HABILITADO"));

		Local local = localRepository.findById(solicitud.getLocal().getId()).orElseThrow();
		assertThat(local.getEstaHabilitado()).isEqualTo(EstadoLocal.HABILITADO);
		verify(notificacionService)
				.notifyResolucionSolicitud(solicitud.getLocal().getEmail(), EstadoSolicitud.APROBADO);
	}

	@Test
	void refuseSolicitud_updatesEstadoAndKeepsLocalBlocked() throws Exception {
		Solicitud solicitud = persistSolicitudPendiente();
		String adminToken = adminToken();

		mockMvc.perform(put("/locales/solicitudes/" + solicitud.getId() + "/rechazar")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estado").value("RECHAZADO"))
				.andExpect(jsonPath("$.estaHabilitado").value("BLOQUEADO"));

		Local local = localRepository.findById(solicitud.getLocal().getId()).orElseThrow();
		assertThat(local.getEstaHabilitado()).isEqualTo(EstadoLocal.BLOQUEADO);
		verify(notificacionService)
				.notifyResolucionSolicitud(solicitud.getLocal().getEmail(), EstadoSolicitud.RECHAZADO);
	}

	@Test
	void approveSolicitud_whenAlreadyResolved_returns409() throws Exception {
		Solicitud solicitud = persistSolicitudPendiente();
		String adminToken = adminToken();

		mockMvc.perform(put("/locales/solicitudes/" + solicitud.getId() + "/aprobar")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken));

		mockMvc.perform(put("/locales/solicitudes/" + solicitud.getId() + "/aprobar")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("Solicitud ya resuelta"));
	}

	@Test
	void getSolicitudImagen_withAdminToken_returnsOk() throws Exception {
		Solicitud solicitud = persistSolicitudPendienteConImagen();
		String adminToken = adminToken();

		mockMvc.perform(get("/locales/solicitudes/" + solicitud.getId() + "/imagenes/0")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk());
	}

	@Test
	void getSolicitudImagen_whenOrdenInvalido_returns404() throws Exception {
		Solicitud solicitud = persistSolicitudPendienteConImagen();
		String adminToken = adminToken();

		mockMvc.perform(get("/locales/solicitudes/" + solicitud.getId() + "/imagenes/99")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Solicitud no encontrada"));
	}

	@Test
	void getSolicitudImagen_withLocalToken_returns403() throws Exception {
		Solicitud solicitud = persistSolicitudPendienteConImagen();
		String localToken = jwtService.generateToken(solicitud.getLocal().getEmail());

		mockMvc.perform(get("/locales/solicitudes/" + solicitud.getId() + "/imagenes/0")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + localToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void approveSolicitud_withLocalToken_returns403() throws Exception {
		Solicitud solicitud = persistSolicitudPendiente();
		String localToken = jwtService.generateToken(solicitud.getLocal().getEmail());

		mockMvc.perform(put("/locales/solicitudes/" + solicitud.getId() + "/aprobar")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + localToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void listSolicitudes_withLocalToken_returns403() throws Exception {
		Solicitud solicitud = persistSolicitudPendiente();
		String localToken = jwtService.generateToken(solicitud.getLocal().getEmail());

		mockMvc.perform(get("/locales/solicitudes")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + localToken))
				.andExpect(status().isForbidden());
	}

	private String adminToken() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "admin-test-" + suffix + "@test.com";
		Administrador administrador = new Administrador(
				email, "$2a$10$dummyhashdummyhashdummyhashdummyhashdummy");
		administradorRepository.save(administrador);
		return jwtService.generateToken(email);
	}

	private Solicitud persistSolicitudPendienteConImagen() throws Exception {
		Solicitud solicitud = persistSolicitudPendiente();
		Local local = solicitud.getLocal();
		MockMultipartFile imagen = new MockMultipartFile(
				"imagen", "producto.jpg", "image/jpeg", minimalJpegBytes());
		String ruta = almacenamientoImagenSolicitudService.storeImagenSolicitud(
				local.getId(), solicitud.getId(), 0, imagen);
		SolicitudImagen solicitudImagen = new SolicitudImagen(ruta, 0);
		solicitudImagen.setSolicitud(solicitud);
		solicitud.getImagenes().add(solicitudImagen);
		return solicitudRepository.save(solicitud);
	}

	private static byte[] minimalJpegBytes() {
		return new byte[] {
				(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01,
				(byte) 0xFF, (byte) 0xD9
		};
	}

	private Solicitud persistSolicitudPendiente() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		Local local = new Local(
				"local-solicitud-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"LocalSolicitud",
				direccion,
				"Razon Social Test",
				rut,
				"BROU",
				"87654321",
				Set.of(MetodoPago.EFECTIVO),
				5,
				10f);
		local.setEstaHabilitado(EstadoLocal.BLOQUEADO);
		local = localRepository.save(local);
		Solicitud solicitud = new Solicitud(local, "Descripcion gastronomica de prueba");
		return solicitudRepository.save(solicitud);
	}

	private Solicitud persistSolicitudConEstado(EstadoSolicitud estado) {
		Solicitud solicitud = persistSolicitudPendiente();
		solicitud.setEstado(estado);
		return solicitudRepository.save(solicitud);
	}
}
