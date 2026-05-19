/*
 * Utilidad para serializar ProblemDetail como application/problem+json en filtros y manejadores de seguridad.
 */
package com.sabore.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Escribe {@link ProblemDetail} como {@code application/problem+json} para filtros servlet y manejadores de seguridad.
 */
@Component
public class ProblemDetailHttpWriter {

	private final ObjectMapper objectMapper;

	public ProblemDetailHttpWriter(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	public void write(HttpServletResponse response, ProblemDetail detail) throws IOException {
		response.setStatus(detail.getStatus());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		objectMapper.writeValue(response.getWriter(), detail);
	}
}
