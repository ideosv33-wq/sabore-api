/*
 * Tests unitarios de JwtService: round-trip firma/parseo y validación de tokens (válido, otra firma, expirado, malformado).
 */
package com.sabore.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.sabore.config.JwtProperties;

class JwtServiceTest {

	private static final String SECRET = "super-secreto-de-prueba-con-suficiente-entropia-1234567890";

	@Test
	void generateToken_yExtractUsername_recuperanElSubject() {
		JwtService service = newService(SECRET, 3_600_000L);

		String token = service.generateToken("cliente@sabore.com");

		assertThat(service.extractUsername(token)).isEqualTo("cliente@sabore.com");
	}

	@Test
	void isValid_tokenRecienGenerado_returnsTrue() {
		JwtService service = newService(SECRET, 3_600_000L);

		String token = service.generateToken("x@sabore.com");

		assertThat(service.isValid(token)).isTrue();
	}

	@Test
	void isValid_tokenFirmadoConOtroSecret_returnsFalse() {
		JwtService emisor = newService("otro-secret-totalmente-distinto-9876543210abcdef", 3_600_000L);
		JwtService validador = newService(SECRET, 3_600_000L);

		String token = emisor.generateToken("x@sabore.com");

		assertThat(validador.isValid(token)).isFalse();
	}

	@Test
	void isValid_tokenExpirado_returnsFalse() {
		JwtService service = newService(SECRET, -1_000L);

		String token = service.generateToken("x@sabore.com");

		assertThat(service.isValid(token)).isFalse();
	}

	@Test
	void isValid_tokenMalformado_returnsFalse() {
		JwtService service = newService(SECRET, 3_600_000L);

		assertThat(service.isValid("esto.no.es.un.jwt")).isFalse();
	}

	@Test
	void isValid_tokenVacio_returnsFalse() {
		JwtService service = newService(SECRET, 3_600_000L);

		assertThat(service.isValid("")).isFalse();
	}

	@Test
	void initKey_secretVacio_lanzaIllegalState() {
		JwtProperties props = new JwtProperties();
		props.setSecret("");
		JwtService service = new JwtService(props);

		assertThatThrownBy(service::initKey).isInstanceOf(IllegalStateException.class);
	}

	private static JwtService newService(String secret, long expirationMs) {
		JwtProperties props = new JwtProperties();
		props.setSecret(secret);
		props.setExpirationMs(expirationMs);
		JwtService service = new JwtService(props);
		service.initKey();
		return service;
	}
}
