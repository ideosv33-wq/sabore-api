/*
 * Regresión: en producción las docs OpenAPI van deshabilitadas
 * (springdoc.api-docs.enabled=false). Verifica que el contexto arranca igual —
 * OpenApiJsonController depende de OpenApiWebMvcResource, que SpringDoc solo
 * publica con api-docs habilitado, así que debe quedar condicionado.
 */
package com.sabore;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"springdoc.api-docs.enabled=false",
		"springdoc.swagger-ui.enabled=false"
})
class OpenApiDisabledContextTest {

	@Test
	void contextLoadsWithDocsDisabled() {
	}

}
