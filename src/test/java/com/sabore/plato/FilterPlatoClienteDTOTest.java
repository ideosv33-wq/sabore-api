/*
 * Tests unitarios de FilterPlatoClienteDTO: defaults y normalización null-safe de nombre y ordenamiento.
 */
package com.sabore.plato;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.sabore.enums.PlatoOrdenamiento;

class FilterPlatoClienteDTOTest {

	@Test
	void nuevo_aplicaDefaultsNombreVacioYOrdenamientoNombreAsc() {
		FilterPlatoClienteDTO filtro = new FilterPlatoClienteDTO();

		assertThat(filtro.getNombre()).isEmpty();
		assertThat(filtro.getOrdenamiento()).isEqualTo(PlatoOrdenamiento.NOMBRE_ASC);
	}

	@Test
	void setNombre_null_seNormalizaAVacio() {
		FilterPlatoClienteDTO filtro = new FilterPlatoClienteDTO();

		filtro.setNombre(null);

		assertThat(filtro.getNombre()).isEmpty();
	}

	@Test
	void setNombre_noNull_seMantiene() {
		FilterPlatoClienteDTO filtro = new FilterPlatoClienteDTO();

		filtro.setNombre("milanesa");

		assertThat(filtro.getNombre()).isEqualTo("milanesa");
	}

	@Test
	void setOrdenamiento_null_seNormalizaANombreAsc() {
		FilterPlatoClienteDTO filtro = new FilterPlatoClienteDTO();

		filtro.setOrdenamiento(null);

		assertThat(filtro.getOrdenamiento()).isEqualTo(PlatoOrdenamiento.NOMBRE_ASC);
	}

	@Test
	void setOrdenamiento_noNull_seMantiene() {
		FilterPlatoClienteDTO filtro = new FilterPlatoClienteDTO();

		filtro.setOrdenamiento(PlatoOrdenamiento.PRECIO_ASC);

		assertThat(filtro.getOrdenamiento()).isEqualTo(PlatoOrdenamiento.PRECIO_ASC);
	}
}
