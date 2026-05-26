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
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import org.springdoc.core.customizers.OperationCustomizer;

import com.sabore.dto.cliente.NewClienteDTO;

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
                                        + "Rutas públicas: POST /login, POST /login-local, POST /login-admin, POST /registrar-cliente, POST /registrar-local. "
                                        + "El resto de /clientes/**, /locales/** y /administradores/** exigen Bearer JWT.")
                        .version("0.0.1"))
                .components(new Components().addSecuritySchemes(BEARER_JWT_SCHEME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT HS256; mismo secreto que app.jwt.secret / JWT_SECRET.")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_JWT_SCHEME));
    }

    @Bean
    public OperationCustomizer customizeMultipart() {
        return (operation, handlerMethod) -> {
            // Buscamos específicamente nuestro endpoint problemático
            if (handlerMethod.getMethod().getName().equals("createCliente")) {
                if (operation.getRequestBody() != null && operation.getRequestBody().getContent() != null) {
                    MediaType multipartContent = operation.getRequestBody().getContent().get("multipart/form-data");
                    if (multipartContent != null && multipartContent.getSchema() != null) {
                        
                        // Obtenemos las propiedades que autodetectó Swagger (datos e imagen)
                        @SuppressWarnings("rawtypes")
                        java.util.Map<String, Schema> properties = multipartContent.getSchema().getProperties();
                        
                        if (properties != null && properties.containsKey("datos")) {
                            // Creamos la referencia al esquema real de tu DTO
                            Schema<?> dtoSchema = new Schema<>().$ref("#/components/schemas/NewClienteDTO");
                            
                            // Reemplazamos el {} vacío por el esquema estructurado
                            properties.put("datos", dtoSchema);
                        }
                    }
                }
            }
            return operation;
        };
    }
}