/*
 * Propiedades de CORS (prefijo app.cors) para orígenes permitidos de clientes navegador.
 */
package com.sabore.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.cors")
public class CorsProperties {

	/** Orígenes exactos separados por comas (p. ej. front en producción). */
	private String allowedOrigins =
			"http://localhost:5173,http://localhost:3000,http://localhost:8081,http://192.168.1.10:8081";

	/**
	 * Patrones de origen (Spring {@code allowedOriginPatterns}) para dev remoto: Expo Web en
	 * {@code :8081}, IPs LAN que cambian. Separados por comas; {@code *} como comodín de segmento.
	 */
	private String allowedOriginPatterns = "";

	public String getAllowedOrigins() {
		return allowedOrigins;
	}

	public void setAllowedOrigins(String allowedOrigins) {
		this.allowedOrigins = allowedOrigins;
	}

	public String getAllowedOriginPatterns() {
		return allowedOriginPatterns;
	}

	public void setAllowedOriginPatterns(String allowedOriginPatterns) {
		this.allowedOriginPatterns = allowedOriginPatterns;
	}

	public List<String> allowedOriginList() {
		return splitCsv(allowedOrigins);
	}

	public List<String> allowedOriginPatternList() {
		return splitCsv(allowedOriginPatterns);
	}

	private static List<String> splitCsv(String csv) {
		return Arrays.stream(csv.split(","))
				.map(String::trim)
				.filter(s -> !s.isEmpty())
				.toList();
	}
}
