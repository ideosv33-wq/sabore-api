/*
 * Expone el contrato OpenAPI en /openapi.json. SpringDoc no puede registrar rutas con
 * sufijo .json (Spring las resuelve como recursos estáticos); el JSON se genera vía
 * OpenApiWebMvcResource en la ruta interna springdoc.api-docs.path.
 */
package com.sabore.config;

import java.util.Locale;

import org.springdoc.webmvc.api.OpenApiWebMvcResource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.core.JsonProcessingException;

import jakarta.servlet.http.HttpServletRequest;

// Depende de OpenApiWebMvcResource, que SpringDoc solo publica con springdoc.api-docs.enabled=true.
// En prod (docs deshabilitadas) no se registra este controller, evitando que la app no arranque.
@RestController
@ConditionalOnProperty(name = "springdoc.api-docs.enabled", havingValue = "true", matchIfMissing = true)
public class OpenApiJsonController {

	/** Debe coincidir con springdoc.api-docs.path en application.properties. */
	static final String INTERNAL_OPENAPI_SPEC_PATH = "/internal/openapi-spec";

	private final OpenApiWebMvcResource openApiWebMvcResource;

	public OpenApiJsonController(OpenApiWebMvcResource openApiWebMvcResource) {
		this.openApiWebMvcResource = openApiWebMvcResource;
	}

	@GetMapping(value = "/openapi.json", produces = MediaType.APPLICATION_JSON_VALUE)
	public byte[] openApiJson(HttpServletRequest request, Locale locale) throws JsonProcessingException {
		return openApiWebMvcResource.openapiJson(request, INTERNAL_OPENAPI_SPEC_PATH, locale);
	}
}
