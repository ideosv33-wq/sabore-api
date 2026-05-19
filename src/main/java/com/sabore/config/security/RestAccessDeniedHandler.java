/*
 * Respuesta HTTP 403 en formato Problem Details cuando el usuario autenticado no tiene permiso.
 */
package com.sabore.config.security;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.sabore.util.ProblemDetailHttpWriter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

	private final ProblemDetailHttpWriter problemDetailHttpWriter;

	public RestAccessDeniedHandler(ProblemDetailHttpWriter problemDetailHttpWriter) {
		this.problemDetailHttpWriter = problemDetailHttpWriter;
	}

	@Override
	public void handle(
			HttpServletRequest request,
			HttpServletResponse response,
			AccessDeniedException accessDeniedException)
			throws IOException {

		String detail = accessDeniedException.getMessage() != null && !accessDeniedException.getMessage().isBlank()
				? accessDeniedException.getMessage()
				: "Acceso denegado";
		ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, detail);
		body.setTitle("Prohibido");
		problemDetailHttpWriter.write(response, body);
	}
}
