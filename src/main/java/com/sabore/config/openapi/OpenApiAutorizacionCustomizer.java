/*
 * Enriquece cada operación OpenAPI con roles autorizados (descripción Swagger y extensión x-roles).
 */
package com.sabore.config.openapi;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;

import com.sabore.usuarios.enums.Rol;
import io.swagger.v3.oas.models.Operation;

@Component
public class OpenApiAutorizacionCustomizer implements OperationCustomizer {

	static final String EXTENSION_ROLES = "x-roles";
	static final String DESCRIPTION_PREFIX = "**Roles autorizados:** ";

	@Override
	public Operation customize(Operation operation, HandlerMethod handlerMethod) {
		AutorizadoPara autorizado = handlerMethod.getMethodAnnotation(AutorizadoPara.class);
		if (autorizado == null) {
			return operation;
		}

		List<String> rolesExtension = resolveRolesExtension(autorizado);
		String rolesText = formatRolesText(autorizado);

		operation.addExtension(EXTENSION_ROLES, rolesExtension);
		String body = operation.getDescription();
		String suffix = body == null || body.isBlank() ? "" : body.trim();
		operation.setDescription(DESCRIPTION_PREFIX + rolesText + (suffix.isEmpty() ? "" : "\n\n" + suffix));
		return operation;
	}

	private static List<String> resolveRolesExtension(AutorizadoPara autorizado) {
		if (autorizado.publico()) {
			return List.of("PUBLICO");
		}
		return Arrays.stream(autorizado.value()).map(Rol::name).toList();
	}

	private static String formatRolesText(AutorizadoPara autorizado) {
		if (autorizado.publico()) {
			return "Público (sin JWT)";
		}
		Rol[] roles = autorizado.value();
		if (roles.length == 0) {
			return "Sin especificar";
		}
		return Arrays.stream(roles).map(Rol::name).collect(Collectors.joining(", "));
	}
}
