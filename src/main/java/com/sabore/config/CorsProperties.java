/*
 * Propiedades de CORS (prefijo app.cors) para orígenes permitidos de clientes navegador.
 */
package com.sabore.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.cors")
public class CorsProperties {

	/** Orígenes permitidos separados por comas para clientes navegador (SPA). */
	private String allowedOrigins =
			"http://localhost:5173,http://localhost:3000,http://localhost:8081,http://192.168.1.10:8081";

	public String getAllowedOrigins() {
		return allowedOrigins;
	}

	public void setAllowedOrigins(String allowedOrigins) {
		this.allowedOrigins = allowedOrigins;
	}

	public List<String> allowedOriginList() {
		return Arrays.stream(allowedOrigins.split(","))
				.map(String::trim)
				.filter(s -> !s.isEmpty())
				.toList();
	}
}
