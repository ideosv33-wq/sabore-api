/*
 * Test de integración que comprueba que /openapi.json expone el esquema de seguridad Bearer JWT.
 */
package com.sabore.config;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocumentationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void internalOpenApiSpecPath_servesOpenApiForSwaggerUi() throws Exception {
		mockMvc.perform(get("/internal/openapi-spec"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.openapi").exists());
	}

	@Test
	void apiDocs_withoutAuth_returnsOpenApiJsonWithSecurityScheme() throws Exception {
		String scheme = "['" + OpenApiConfig.BEARER_JWT_SCHEME + "']";
		mockMvc.perform(get("/openapi.json"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.openapi").exists())
				.andExpect(jsonPath("$.components.securitySchemes" + scheme).exists())
				.andExpect(jsonPath("$.components.securitySchemes" + scheme + ".type").value("http"))
				.andExpect(jsonPath("$.components.securitySchemes" + scheme + ".scheme").value("bearer"));
	}

	@Test
	void apiDocs_loginOperation_exposesAuthorizedRoles() throws Exception {
		mockMvc.perform(get("/openapi.json"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/login'].post['x-roles'][0]").value("PUBLICO"))
				.andExpect(jsonPath("$.paths['/login'].post.description").value(containsString("Roles autorizados")));
	}

	@Test
	void apiDocs_loginAdminOperation_exposesPublicRole() throws Exception {
		mockMvc.perform(get("/openapi.json"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/login-admin'].post['x-roles'][0]").value("PUBLICO"));
	}

	@Test
	void apiDocs_registrarClienteOperation_exposesPublicRole() throws Exception {
		mockMvc.perform(get("/openapi.json"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/registrar-cliente'].post['x-roles'][0]").value("PUBLICO"));
	}

	@Test
	void apiDocs_createPlatoOperation_datosPartUsesJsonMediaType() throws Exception {
		mockMvc.perform(get("/openapi.json"))
				.andExpect(status().isOk())
				.andExpect(jsonPath(
								"$.paths['/locales/yo/platos'].post.requestBody.content['multipart/form-data'].encoding.datos.contentType")
						.value("application/json"));
	}

	@Test
	void apiDocs_registrarTokenFcm_exposesClienteRole() throws Exception {
		mockMvc.perform(get("/openapi.json"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/clientes/yo/registrar-token'].post['x-roles'][0]").value("CLIENTE"))
				.andExpect(jsonPath("$.paths['/clientes/yo/registrar-token'].delete['x-roles'][0]").value("CLIENTE"));
	}

	@Test
	void apiDocs_endpointsBajoClientes_compartenTagCliente() throws Exception {
		mockMvc.perform(get("/openapi.json"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/clientes/yo'].get.tags[0]").value("Cliente"))
				.andExpect(jsonPath("$.paths['/clientes/yo'].put.tags[0]").value("Cliente"))
				.andExpect(jsonPath("$.paths['/clientes/yo/pedidos'].post.tags[0]").value("Cliente"))
				.andExpect(jsonPath("$.paths['/clientes/{id}/foto'].get.tags[0]").value("Cliente"))
				.andExpect(jsonPath("$.paths['/cliente/locales'].get.tags[0]").value("Cliente"));
	}
}
