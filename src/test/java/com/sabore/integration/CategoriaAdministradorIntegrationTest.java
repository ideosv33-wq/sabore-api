/*
 * Tests HTTP de gestión del catálogo de categorías por administrador.
 */
package com.sabore.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.auth.JwtService;
import com.sabore.categoria.Categoria;
import com.sabore.categoria.CategoriaRepository;
import com.sabore.enums.Departamento;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.MetodoPago;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.administrador.Administrador;
import com.sabore.usuario.administrador.AdministradorRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CategoriaAdministradorIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private AdministradorRepository administradorRepository;

	@Autowired
	private JwtService jwtService;

	@Test
	void listCategorias_withAdminToken_returnsAllIncludingInactive() throws Exception {
		Categoria inactiva = categoriaRepository.save(new Categoria("CatInactivaHttp"));
		inactiva.setActiva(false);
		categoriaRepository.save(inactiva);
		String adminToken = adminToken();

		mockMvc.perform(get("/administradores/categorias")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.nombre=='CatInactivaHttp')].activa").value(false));
	}

	@Test
	void createCategoria_withAdminToken_returnsCreated() throws Exception {
		String adminToken = adminToken();

		mockMvc.perform(post("/administradores/categorias")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"nombre\":\"Bebidas Calientes\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.nombre").value("Bebidas Calientes"))
				.andExpect(jsonPath("$.activa").value(true));
	}

	@Test
	void createCategoria_nombreDuplicado_returns409() throws Exception {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		categoriaRepository.save(new Categoria("Duplicada" + suffix));
		String adminToken = adminToken();

		mockMvc.perform(post("/administradores/categorias")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"nombre\":\"duplicada" + suffix + "\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("Nombre de categoría duplicado"));
	}

	@Test
	void updateCategoria_withAdminToken_returnsUpdated() throws Exception {
		Categoria categoria = categoriaRepository.save(new Categoria("Original"));
		String adminToken = adminToken();

		mockMvc.perform(put("/administradores/categorias/" + categoria.getId())
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"nombre\":\"Renombrada\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.nombre").value("Renombrada"));
	}

	@Test
	void deactivateCategoria_withAdminToken_returnsNoContent() throws Exception {
		Categoria categoria = categoriaRepository.save(new Categoria("ParaBaja"));
		String adminToken = adminToken();

		mockMvc.perform(delete("/administradores/categorias/" + categoria.getId())
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isNoContent());

		assertThat(categoriaRepository.findById(categoria.getId()).orElseThrow().isActiva()).isFalse();
	}

	@Test
	void activateCategoria_withAdminToken_returnsOk() throws Exception {
		Categoria categoria = categoriaRepository.save(new Categoria("ParaReactivarHttp"));
		categoria.setActiva(false);
		categoriaRepository.save(categoria);
		String adminToken = adminToken();

		mockMvc.perform(put("/administradores/categorias/" + categoria.getId() + "/activar")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.activa").value(true))
				.andExpect(jsonPath("$.nombre").value("ParaReactivarHttp"));
	}

	@Test
	void activateCategoria_idempotente() throws Exception {
		Categoria categoria = categoriaRepository.save(new Categoria("YaActivaHttp"));
		String adminToken = adminToken();

		mockMvc.perform(put("/administradores/categorias/" + categoria.getId() + "/activar")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.activa").value(true));

		mockMvc.perform(put("/administradores/categorias/" + categoria.getId() + "/activar")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.activa").value(true));
	}

	@Test
	void getCategorias_localVeCategoriaReactivada() throws Exception {
		Local local = persistLocal();
		Categoria categoria = categoriaRepository.save(new Categoria("ReactivadaVisible"));
		categoria.setActiva(false);
		categoriaRepository.save(categoria);
		String adminToken = adminToken();
		String localToken = jwtService.generateToken(local.getEmail());

		mockMvc.perform(put("/administradores/categorias/" + categoria.getId() + "/activar")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk());

		mockMvc.perform(get("/categorias").header(HttpHeaders.AUTHORIZATION, "Bearer " + localToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.nombre=='ReactivadaVisible')].activa").value(true));
	}

	@Test
	void listCategorias_withoutToken_returns401() throws Exception {
		mockMvc.perform(get("/administradores/categorias")).andExpect(status().isUnauthorized());
	}

	@Test
	void createCategoria_withLocalToken_returns403() throws Exception {
		Local local = persistLocal();
		String localToken = jwtService.generateToken(local.getEmail());

		mockMvc.perform(post("/administradores/categorias")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + localToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"nombre\":\"SinPermiso\"}"))
				.andExpect(status().isForbidden());
	}

	@Test
	void getCategorias_localSoloVeActivas() throws Exception {
		Local local = persistLocal();
		Categoria inactiva = categoriaRepository.save(new Categoria("NoVisibleLocal"));
		inactiva.setActiva(false);
		categoriaRepository.save(inactiva);
		String localToken = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/categorias").header(HttpHeaders.AUTHORIZATION, "Bearer " + localToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.nombre=='NoVisibleLocal')]").doesNotExist());
	}

	@Test
	void createPlato_conCategoriaInactiva_returns404() throws Exception {
		Local local = persistLocal();
		Categoria inactiva = categoriaRepository.save(new Categoria("InactivaPlato"));
		inactiva.setActiva(false);
		categoriaRepository.save(inactiva);
		String localToken = jwtService.generateToken(local.getEmail());

		String datosJson = String.format(
				"{\"nombre\":\"Plato Test\",\"descripcion\":\"Desc test\",\"precio\":100.0,\"categoriaIds\":[%d]}",
				inactiva.getId());
		MockMultipartFile datos = new MockMultipartFile(
				"datos", "datos", MediaType.APPLICATION_JSON_VALUE, datosJson.getBytes());

		mockMvc.perform(multipart("/locales/yo/platos")
						.file(datos)
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + localToken))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Categoría no encontrada"));
	}

	private String adminToken() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "admin-cat-http-" + suffix + "@test.com";
		administradorRepository.save(new Administrador(
				email, "$2a$10$dummyhashdummyhashdummyhashdummyhashdummy"));
		return jwtService.generateToken(email);
	}

	private Local persistLocal() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		Local local = new Local(
				"local-cat-http-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"LocalCatHttp",
				direccion,
				"Razon Social Http",
				rut,
				"BROU",
				"87654321",
				Set.of(MetodoPago.EFECTIVO),
				5,
				10f);
		local.setEstaHabilitado(EstadoLocal.HABILITADO);
		return localRepository.save(local);
	}
}
