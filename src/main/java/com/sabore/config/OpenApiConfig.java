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
								"API Sabore. Cada operación indica **Roles autorizados** (extensión x-roles). "
										+ "Rutas públicas: POST /login, POST /clientes, POST /locales/solicitudes. "
										+ "El resto de /clientes/**, /locales/**, /media/locales/** y /administradores/** exigen Bearer JWT.")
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
