/*
 * Tests de integración (MockMvc standalone) de PlatoController: binding multipart, @Valid,
 * status codes, extracción del Authentication y delegación al PlatoService (mockeado).
 */
package com.sabore.plato;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.exception.GlobalExceptionHandler;
import com.sabore.exception.ImagenInvalidaException;
import com.sabore.exception.PlatoNotFoundException;

@ExtendWith(MockitoExtension.class)
class PlatoControllerTest {

	private static final String LOCAL_EMAIL = "local@sabore.com";

	@Mock
	private PlatoService platoService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new PlatoController(platoService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	// ── create ─────────────────────────────────────────────────────────────────

	@Test
	void createPlato_datosValidos_devuelve201YDelegaConPrincipal() throws Exception {
		PlatoResponse resp = new PlatoResponse(1L, 10L, "Mi Local", "Pizza muzzarella", "desc", 450.0f, true, "img/1.jpg");
		when(platoService.createPlato(eq(LOCAL_EMAIL), any(NewPlatoDTO.class), any()))
				.thenReturn(resp);

		mockMvc.perform(multipart("/locales/yo/platos")
						.file(jsonPart(validCreateJson()))
						.file(imagenPart())
						.principal(auth()))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.nombre").value("Pizza muzzarella"));

		NewPlatoDTO capturado = capturarCreate();
		org.assertj.core.api.Assertions.assertThat(capturado.nombre()).isEqualTo("Pizza muzzarella");
		org.assertj.core.api.Assertions.assertThat(capturado.precio()).isEqualTo(450.0f);
		org.assertj.core.api.Assertions.assertThat(capturado.categoriaIds()).containsExactly(1L);
	}

	@Test
	void createPlato_nombreVacio_devuelve400ProblemDetail() throws Exception {
		mockMvc.perform(multipart("/locales/yo/platos")
						.file(jsonPart("{\"nombre\":\"\",\"descripcion\":\"d\",\"precio\":450.0,\"categoriaIds\":[1]}"))
						.principal(auth()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Validación fallida"))
				.andExpect(jsonPath("$.errors.nombre").exists());
	}

	// ── update ─────────────────────────────────────────────────────────────────

	@Test
	void updatePlato_datosValidos_devuelve200YDelega() throws Exception {
		PlatoResponse resp = new PlatoResponse(1L, 10L, "Mi Local", "Pizza", "desc", 500.0f, false, "img/1.jpg");
		when(platoService.updatePlatoForOwner(eq(LOCAL_EMAIL), eq(1L), any(UpdatePlatoDTO.class), any()))
				.thenReturn(resp);

		mockMvc.perform(multipart(HttpMethod.PUT, "/locales/yo/platos/{id}", 1L)
						.file(jsonPart("{\"nombre\":\"Pizza\",\"precio\":500.0}"))
						.principal(auth()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.precio").value(500.0));

		ArgumentCaptor<UpdatePlatoDTO> cap = ArgumentCaptor.forClass(UpdatePlatoDTO.class);
		verify(platoService).updatePlatoForOwner(eq(LOCAL_EMAIL), eq(1L), cap.capture(), any());
		org.assertj.core.api.Assertions.assertThat(cap.getValue().nombre()).isEqualTo("Pizza");
		org.assertj.core.api.Assertions.assertThat(cap.getValue().precio()).isEqualTo(500.0f);
	}

	@Test
	void updatePlato_precioNegativo_devuelve400() throws Exception {
		mockMvc.perform(multipart(HttpMethod.PUT, "/locales/yo/platos/{id}", 1L)
						.file(jsonPart("{\"precio\":-5.0}"))
						.principal(auth()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Validación fallida"))
				.andExpect(jsonPath("$.errors.precio").exists());
	}

	// ── get / list ─────────────────────────────────────────────────────────────

	@Test
	void getPlato_existente_devuelve200() throws Exception {
		when(platoService.getPlatoByIdForOwner(LOCAL_EMAIL, 1L))
				.thenReturn(new PlatoResponse(1L, 10L, "Mi Local", "Pizza", "d", 100f, true, null));

		mockMvc.perform(get("/locales/yo/platos/{id}", 1L).principal(auth()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1));
	}

	@Test
	void getPlato_noExiste_devuelve404() throws Exception {
		when(platoService.getPlatoByIdForOwner(LOCAL_EMAIL, 1L))
				.thenThrow(new PlatoNotFoundException("no existe"));

		mockMvc.perform(get("/locales/yo/platos/{id}", 1L).principal(auth()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Plato no encontrado"));
	}

	@Test
	void getPlatos_conFiltroDisponibilidad_devuelveListaYDelega() throws Exception {
		when(platoService.getPlatosByFilterForOwner(eq(LOCAL_EMAIL), any(FilterPlatoDTO.class)))
				.thenReturn(java.util.List.of(
						new PlatoResponse(1L, 10L, "Mi Local", "Pizza", "d", 100f, true, null)));

		mockMvc.perform(get("/locales/yo/platos").param("estaDisponible", "true").principal(auth()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(1));

		ArgumentCaptor<FilterPlatoDTO> cap = ArgumentCaptor.forClass(FilterPlatoDTO.class);
		verify(platoService).getPlatosByFilterForOwner(eq(LOCAL_EMAIL), cap.capture());
		org.assertj.core.api.Assertions.assertThat(cap.getValue().estaDisponible()).isTrue();
	}

	// ── imagen ─────────────────────────────────────────────────────────────────

	@Test
	void getPlatoImagen_existe_devuelve200ConContentTypeImagen(@TempDir Path tmp) throws Exception {
		Path archivo = tmp.resolve("1.jpg");
		Files.write(archivo, new byte[] { 1, 2, 3 });
		when(platoService.getPlatoImagenPathForOwner(LOCAL_EMAIL, 1L))
				.thenReturn(new PlatoService.PathHolder(archivo, "img/1.jpg"));

		mockMvc.perform(get("/locales/yo/platos/{id}/imagen", 1L).principal(auth()))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.IMAGE_JPEG_VALUE));
	}

	@Test
	void getPlatoImagen_inexistente_devuelve400() throws Exception {
		Path archivo = java.nio.file.Paths.get("no-existe-12345.jpg");
		when(platoService.getPlatoImagenPathForOwner(LOCAL_EMAIL, 1L))
				.thenReturn(new PlatoService.PathHolder(archivo, "img/missing.jpg"));

		mockMvc.perform(get("/locales/yo/platos/{id}/imagen", 1L).principal(auth()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Imagen inválida"));
	}

	// ── helpers ────────────────────────────────────────────────────────────────

	private NewPlatoDTO capturarCreate() {
		ArgumentCaptor<NewPlatoDTO> cap = ArgumentCaptor.forClass(NewPlatoDTO.class);
		verify(platoService).createPlato(eq(LOCAL_EMAIL), cap.capture(), any());
		return cap.getValue();
	}

	private static Authentication auth() {
		return new TestingAuthenticationToken(LOCAL_EMAIL, "cred", "ROLE_LOCAL");
	}

	private static String validCreateJson() {
		return "{\"nombre\":\"Pizza muzzarella\",\"descripcion\":\"Masa fina\",\"precio\":450.0,"
				+ "\"categoriaIds\":[1]}";
	}

	private static MockMultipartFile jsonPart(String json) {
		return new MockMultipartFile("datos", "datos", MediaType.APPLICATION_JSON_VALUE, json.getBytes());
	}

	private static MockMultipartFile imagenPart() {
		return new MockMultipartFile("imagen", "foto.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[] { 1, 2 });
	}
}
