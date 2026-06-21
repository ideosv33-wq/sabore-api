/*
 * PLANTILLA — Test de serialización/deserialización JSON de un DTO (@JsonTest).
 * Verifica el contrato JSON (formato de fechas dd/MM/yyyy, nombres camelCase ES,
 * campos opcionales). Copiá, renombrá a <Dto>JsonTest, quitá @Disabled.
 */
package com.sabore.templates;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.context.annotation.Import;

import com.sabore.config.JacksonConfig;

@Disabled("Plantilla de referencia: no se ejecuta. Copiar al package del DTO.")
@JsonTest
@Import(JacksonConfig.class) // usa la misma config Jackson que producción (formatos de fecha, etc.)
class JsonTestTemplate {

	// TODO: inyectar el tester tipado del DTO bajo prueba.
	// @Autowired private JacksonTester<FooDTO> json;

	@Test
	void deserialize_formatoEsperado() throws Exception {
		// FooDTO dto = json.parse("""
		//         { "fechaInicio": "01/06/2026", "campo": "valor" }
		//         """).getObject();
		// assertThat(dto.fechaInicio()).isEqualTo(LocalDate.of(2026, 6, 1));
		assertThat(true).isTrue(); // TODO: reemplazar por aserciones reales
	}

	@Test
	void serialize_formatoEsperado() throws Exception {
		// FooDTO dto = new FooDTO(...);
		// assertThat(json.write(dto)).hasJsonPathValue("$.campo");
		assertThat(true).isTrue(); // TODO: reemplazar por aserciones reales
	}
}
