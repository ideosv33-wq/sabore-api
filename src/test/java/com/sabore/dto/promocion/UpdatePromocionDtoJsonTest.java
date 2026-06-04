/*
 * Comprueba deserialización de UpdatePromocionDTO y el flag diaAplicaSpecified.
 */
package com.sabore.dto.promocion;

import static org.assertj.core.api.Assertions.assertThat;

import com.sabore.promocion.UpdatePromocionDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import org.springframework.context.annotation.Import;

import com.sabore.config.JacksonConfig;
import com.sabore.enums.DiaSemana;

@JsonTest
@Import(JacksonConfig.class)
class UpdatePromocionDtoJsonTest {

	@Autowired
	private JacksonTester<UpdatePromocionDTO> json;

	@Test
	void omitDiaAplica_noMarcaSpecified() throws Exception {
		UpdatePromocionDTO dto = json.parse("{\"porcentajeDescuento\": 20}").getObject();

		assertThat(dto.isDiaAplicaSpecified()).isFalse();
		assertThat(dto.getDiaAplica()).isNull();
	}

	@Test
	void diaAplicaNull_marcaSpecifiedParaTodosLosDias() throws Exception {
		UpdatePromocionDTO dto = json.parse("{\"diaAplica\": null}").getObject();

		assertThat(dto.isDiaAplicaSpecified()).isTrue();
		assertThat(dto.getDiaAplica()).isNull();
	}

	@Test
	void diaAplicaMartes_marcaSpecified() throws Exception {
		UpdatePromocionDTO dto = json.parse("{\"diaAplica\": \"MARTES\"}").getObject();

		assertThat(dto.isDiaAplicaSpecified()).isTrue();
		assertThat(dto.getDiaAplica()).isEqualTo(DiaSemana.MARTES);
	}
}
