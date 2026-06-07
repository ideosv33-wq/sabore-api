/*
 * Comprueba deserialización JSON de NewPromocionDTO con fechas dd/MM/yyyy.
 */
package com.sabore.dto.promocion;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import com.sabore.promocion.NewPromocionDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;

import com.sabore.config.JacksonConfig;
import com.sabore.enums.DiaSemana;
import org.springframework.context.annotation.Import;

@JsonTest
@Import(JacksonConfig.class)
class NewPromocionDtoJsonTest {

	@Autowired
	private JacksonTester<NewPromocionDTO> json;

	@Test
	void deserializeFechasEnFormatoDdMmYyyy() throws Exception {
		NewPromocionDTO dto = json.parse(
						"""
						{
						  "fechaInicio": "01/06/2026",
						  "fechaFin": "30/06/2026",
						  "diaAplica": "VIERNES",
						  "porcentajeDescuento": 15
						}
						""")
				.getObject();

		assertThat(dto.fechaInicio()).isEqualTo(LocalDate.of(2026, 6, 1));
		assertThat(dto.fechaFin()).isEqualTo(LocalDate.of(2026, 6, 30));
		assertThat(dto.diaAplica()).isEqualTo(DiaSemana.VIERNES);
		assertThat(dto.porcentajeDescuento()).isEqualTo(15);
	}

	@Test
	void deserializeSinDiaAplica_quedaNull() throws Exception {
		NewPromocionDTO dto = json.parse(
						"""
						{
						  "fechaInicio": "01/06/2026",
						  "fechaFin": "30/06/2026",
						  "porcentajeDescuento": 10
						}
						""")
				.getObject();

		assertThat(dto.diaAplica()).isNull();
		assertThat(dto.porcentajeDescuento()).isEqualTo(10);
	}
}
