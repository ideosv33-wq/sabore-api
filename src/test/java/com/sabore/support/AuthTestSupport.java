/*
 * Helper de autenticación para tests de integración: genera el JWT real y el
 * header Authorization a partir de un email, usando el JwtService de la app.
 */
package com.sabore.support;

import org.springframework.http.HttpHeaders;

import com.sabore.auth.JwtService;

public final class AuthTestSupport {

	private final JwtService jwtService;

	public AuthTestSupport(JwtService jwtService) {
		this.jwtService = jwtService;
	}

	/** Token JWT firmado para el subject (email) dado. */
	public String token(String email) {
		return jwtService.generateToken(email);
	}

	/** Valor del header Authorization: "Bearer &lt;token&gt;". */
	public String bearer(String email) {
		return "Bearer " + token(email);
	}

	/** HttpHeaders con Authorization ya seteado, listo para MockMvc. */
	public HttpHeaders headers(String email) {
		HttpHeaders headers = new HttpHeaders();
		headers.add(HttpHeaders.AUTHORIZATION, bearer(email));
		return headers;
	}
}
