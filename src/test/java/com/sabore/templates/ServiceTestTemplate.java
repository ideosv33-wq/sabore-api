/*
 * PLANTILLA — Test unitario de servicio (Mockito, sin Spring ni BD).
 * Copiá este archivo al package de la clase bajo prueba (espejando main),
 * renombralo a <Servicio>Test, quitá @Disabled y completá los TODO.
 */
package com.sabore.templates;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.sabore.support.ClienteBuilder;
import com.sabore.usuario.cliente.Cliente;

@Disabled("Plantilla de referencia: no se ejecuta. Copiar al package del servicio bajo prueba.")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ServiceTestTemplate {

	// TODO: declarar las dependencias como mocks.
	// @Mock private FooRepository fooRepository;

	// TODO: el servicio bajo prueba, con los mocks inyectados.
	// @InjectMocks private FooService fooService;

	// TODO: si hace falta estado común, inicializarlo en @BeforeEach con los Builder de support/.
	// @BeforeEach void setUp() { ... }

	// ── caso feliz ────────────────────────────────────────────────────────────

	@Test
	void metodo_escenario_resultadoEsperado() {
		// Arrange: armá entidades válidas con los Builder y programá los mocks (when(...)).
		Cliente cliente = ClienteBuilder.unCliente().withId(1L).verificado(true).build();

		// Act: invocá el método bajo prueba.
		// FooResponse response = fooService.hacerAlgo(cliente.getEmail());

		// Assert: verificá el resultado con AssertJ y verify(...) sobre los mocks.
		assertThat(cliente.isVerificado()).isTrue(); // TODO: reemplazar por aserciones reales
	}

	// ── validaciones de dominio (excepciones) ───────────────────────────────────

	// @Test
	// void metodo_condicionInvalida_lanzaExcepcion() {
	//     assertThatThrownBy(() -> fooService.hacerAlgo(...))
	//             .isInstanceOf(FooException.class);
	// }
}
