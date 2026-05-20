/*
 * Test de integración que comprueba que /v3/api-docs expone el esquema de seguridad Bearer JWT.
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
	void apiDocs_withoutAuth_returnsOpenApiJsonWithSecurityScheme() throws Exception {
		String scheme = "['" + OpenApiConfig.BEARER_JWT_SCHEME + "']";
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.openapi").exists())
				.andExpect(jsonPath("$.components.securitySchemes" + scheme).exists())
				.andExpect(jsonPath("$.components.securitySchemes" + scheme + ".type").value("http"))
				.andExpect(jsonPath("$.components.securitySchemes" + scheme + ".scheme").value("bearer"));
	}

	@Test
	void apiDocs_loginOperation_exposesAuthorizedRoles() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/login'].post['x-roles'][0]").value("PUBLICO"))
				.andExpect(jsonPath("$.paths['/login'].post.description").value(containsString("Roles autorizados")));
	}

	@Test
	void apiDocs_clienteYoOperation_exposesClienteRole() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/clientes/yo'].get['x-roles'][0]").value("CLIENTE"));
	}

	@Test
	void apiDocs_createPlatoOperation_datosPartUsesJsonMediaType() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath(
								"$.paths['/locales/yo/platos'].post.requestBody.content['multipart/form-data'].schema.properties.datos.contentMediaType")
						.value("application/json"));
	}
}
