/*
 * Tests de integración de ConfigUsuarioService.updateLocal (perfil del local autenticado):
 * campos parciales, dirección geocodificada, imagen de perfil, validaciones y denegaciones.
 * RoutingAPIsService (TomTom) mockeado con @MockitoBean.
 */
package com.sabore.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.MetodoPago;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;
import com.sabore.usuario.local.UpdateLocalRequest;

@SpringBootTest
@Transactional
class ConfigUsuarioServiceLocalTest {

	@Autowired
	private ConfigUsuarioService configUsuarioService;

	@Autowired
	private LocalRepository localRepository;

	@MockitoBean
	private RoutingAPIsService routingAPIsService;

	@BeforeEach
	void stubRouting() {
		doNothing().when(routingAPIsService).validarDireccion(any(Direccion.class));
		when(routingAPIsService.geocodificar(any(Direccion.class)))
				.thenReturn(new RoutingAPIsService.Coordenada(-34.9, -56.1, "Centro"));
	}

	@Test
	void updateLocal_soloNombre_persisteCambio() {
		Local local = persistLocal();
		UpdateLocalRequest request = new UpdateLocalRequest("Nuevo Local", null, null, null, null);

		configUsuarioService.updateLocal(local.getEmail(), request, null);

		assertThat(localRepository.findById(local.getId()).orElseThrow().getNombre()).isEqualTo("Nuevo Local");
	}

	@Test
	void updateLocal_rangoKM_persistaCambio() {
		Local local = persistLocal();
		UpdateLocalRequest request = new UpdateLocalRequest(null, null, null, 25, null);

		configUsuarioService.updateLocal(local.getEmail(), request, null);

		assertThat(localRepository.findById(local.getId()).orElseThrow().getRangoKM()).isEqualTo(25);
	}

	@Test
	void updateLocal_precioKM_conNombre_persistaAmbos() {
		Local local = persistLocal();
		UpdateLocalRequest request = new UpdateLocalRequest("Otro Nombre", null, null, null, 30.5f);

		configUsuarioService.updateLocal(local.getEmail(), request, null);

		Local actualizado = localRepository.findById(local.getId()).orElseThrow();
		assertThat(actualizado.getNombre()).isEqualTo("Otro Nombre");
		assertThat(actualizado.getPrecioKM()).isEqualTo(30.5f);
	}

	@Test
	void updateLocal_direccion_geocodificaConTomTom() {
		Local local = persistLocal();
		DireccionRequest direccion = new DireccionRequest(Departamento.MONTEVIDEO, "Pocitos", "Av Italia", 500, null);
		UpdateLocalRequest request = new UpdateLocalRequest(null, null, direccion, null, null);

		configUsuarioService.updateLocal(local.getEmail(), request, null);

		verify(routingAPIsService).validarDireccion(any(Direccion.class));
		verify(routingAPIsService).geocodificar(any(Direccion.class));
		Direccion actualizada = localRepository.findById(local.getId()).orElseThrow().getDireccion();
		assertThat(actualizada.getLat()).isEqualTo(-34.9);
		assertThat(actualizada.getLon()).isEqualTo(-56.1);
	}

	@Test
	void updateLocal_conImagen_seteaFotoPath() {
		Local local = persistLocal();
		UpdateLocalRequest request = new UpdateLocalRequest("Con Foto", null, null, null, null);

		configUsuarioService.updateLocal(local.getEmail(), request, imagen());

		String fotoPath = localRepository.findById(local.getId()).orElseThrow().getFotoPath();
		assertThat(fotoPath).isNotNull().endsWith("profile.jpg");
	}

	@Test
	void updateLocal_conImagen_borraFotoAnterior() {
		Local local = persistLocal();
		local.setFotoPath("usuarios/local/viejo/profile.jpg");
		localRepository.save(local);
		UpdateLocalRequest request = new UpdateLocalRequest("Con Foto", null, null, null, null);

		configUsuarioService.updateLocal(local.getEmail(), request, imagen());

		String fotoPath = localRepository.findById(local.getId()).orElseThrow().getFotoPath();
		assertThat(fotoPath).isNotEqualTo("usuarios/local/viejo/profile.jpg").endsWith("profile.jpg");
	}

	@Test
	void updateLocal_sinCampos_lanzaBadRequest() {
		Local local = persistLocal();
		UpdateLocalRequest request = new UpdateLocalRequest(null, null, null, null, null);

		assertThatThrownBy(() -> configUsuarioService.updateLocal(local.getEmail(), request, null))
				.isInstanceOf(ResponseStatusException.class)
				.extracting(ex -> ((ResponseStatusException) ex).getStatusCode().value())
				.isEqualTo(400);
	}

	@Test
	void updateLocal_emailInexistente_lanzaNotFound() {
		UpdateLocalRequest request = new UpdateLocalRequest("X", null, null, null, null);

		assertThatThrownBy(() -> configUsuarioService.updateLocal("no-existe@sabore.com", request, null))
				.isInstanceOf(UsuarioNotFoundException.class);
	}

	// ── helpers ────────────────────────────────────────────────────────────────

	private static MultipartFile imagen() {
		return new MockMultipartFile("imagen", "foto.jpg", "image/jpeg", new byte[] { 1, 2, 3 });
	}

	private Local persistLocal() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1000000000000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		Local local = new Local(
				"local-cus-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"LocalCus",
				direccion,
				"Razon Social",
				rut,
				"BROU",
				"87654321",
				Set.of(MetodoPago.EFECTIVO),
				5,
				10f);
		local.setEstaHabilitado(EstadoLocal.HABILITADO);
		local.setEstaDisponible(DisponibilidadLocal.DISPONIBLE);
		return localRepository.save(local);
	}
}
