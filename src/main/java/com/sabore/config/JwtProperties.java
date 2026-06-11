/*
 * Propiedades del JWT (prefijo app.jwt): secreto de firma HS256 y duración del token en milisegundos.
 */
package com.sabore.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

	/**
	 * Material de clave simétrica; se reduce a hash de 256 bits para HS256. En producción vía {@code APP_JWT_SECRET}.
	 */
	private String secret = "";

	private long expirationMs = 86_400_000L;

	public String getSecret() {
		return secret;
	}

	public void setSecret(String secret) {
		this.secret = secret;
	}

	public long getExpirationMs() {
		return expirationMs;
	}

	public void setExpirationMs(long expirationMs) {
		this.expirationMs = expirationMs;
	}
}
