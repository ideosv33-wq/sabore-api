/*
 * Tests unitarios de CodigoVerificacion: formato del token de 6 dígitos y lógica de expiración.
 */
package com.sabore.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.time.LocalDateTime;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class CodigoVerificacionTest {

	@RepeatedTest(20)
	void nuevo_generaTokenDeSeisDigitos() {
		CodigoVerificacion codigo = new CodigoVerificacion();

		assertThat(codigo.getCodigo()).matches("\\d{6}");
	}

	@Test
	void nuevo_noEstaExpirado() {
		CodigoVerificacion codigo = new CodigoVerificacion();

		assertThat(codigo.estaExpirado()).isFalse();
	}

	@Test
	void estaExpirado_true_cuandoExpiracionEnElPasado() {
		CodigoVerificacion codigo = new CodigoVerificacion();
		ReflectionTestUtils.setField(codigo, "expiracion", LocalDateTime.now().minusMinutes(1));

		assertThat(codigo.estaExpirado()).isTrue();
	}

	@Test
	void estaExpirado_false_cuandoExpiracionEnElFuturo() {
		CodigoVerificacion codigo = new CodigoVerificacion();
		ReflectionTestUtils.setField(codigo, "expiracion", LocalDateTime.now().plusMinutes(5));

		assertThat(codigo.estaExpirado()).isFalse();
	}

	@Test
	void setUsuario_asignaYExponeElUsuario() {
		CodigoVerificacion codigo = new CodigoVerificacion();
		Usuario usuario = mock(Usuario.class);

		codigo.setUsuario(usuario);

		assertThat(codigo.getUsuario()).isSameAs(usuario);
	}
}
