/*
 * Configuración de OpenAPI/SpringDoc: metadatos de la API y esquema de seguridad Bearer JWT en Swagger UI.
 */
package com.sabore.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

	public static final String BEARER_JWT_SCHEME = "bearer-jwt";

	@Bean
	public OpenAPI openAPI() {
		return new OpenAPI()
				.info(new Info()
						.title("Sabore API")
						.description(
								"Plantilla REST. Registro (POST /api/v1/users) e inicio de sesión (POST /api/v1/auth/login) para obtener JWT; el resto de rutas /api/** exigen Bearer JWT (JWT_SECRET).")
						.version("0.0.1"))
				.components(new Components().addSecuritySchemes(BEARER_JWT_SCHEME,
						new SecurityScheme()
								.type(SecurityScheme.Type.HTTP)
								.scheme("bearer")
								.bearerFormat("JWT")
								.description("JWT HS256; mismo secreto que app.jwt.secret / JWT_SECRET.")))
				.addSecurityItem(new SecurityRequirement().addList(BEARER_JWT_SCHEME));
	}
}
