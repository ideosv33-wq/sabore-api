/*
 * Respuesta HTTP 401 en formato Problem Details cuando falta o falla la autenticación en rutas protegidas.
 */
package com.sabore.config.security;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import com.sabore.util.ProblemDetailHttpWriter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

	private final ProblemDetailHttpWriter problemDetailHttpWriter;

	public RestAuthenticationEntryPoint(ProblemDetailHttpWriter problemDetailHttpWriter) {
		this.problemDetailHttpWriter = problemDetailHttpWriter;
	}

	@Override
	public void commence(
			HttpServletRequest request,
			HttpServletResponse response,
			AuthenticationException authException)
			throws IOException {

		String detail = authException.getMessage() != null && !authException.getMessage().isBlank()
				? authException.getMessage()
				: "Se requiere autenticación";
		ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, detail);
		body.setTitle("No autorizado");
		problemDetailHttpWriter.write(response, body);
	}
}
