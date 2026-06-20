/*
 * Tests del enum PeriodoHistorialPedido y del DTO de filtros del historial de pedidos.
 */
package com.sabore.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.sabore.enums.PeriodoHistorialPedido;
import com.sabore.pedido.FilterPedidoDTO;

class FilterPedidoDTOTest {

	@Test
	void periodoHistorialPedido_exponeDiasCorridos() {
		assertThat(PeriodoHistorialPedido.ULTIMA_SEMANA.getDias()).isEqualTo(7);
		assertThat(PeriodoHistorialPedido.ULTIMOS_15_DIAS.getDias()).isEqualTo(15);
		assertThat(PeriodoHistorialPedido.ULTIMO_MES.getDias()).isEqualTo(30);
		assertThat(PeriodoHistorialPedido.ULTIMOS_3_MESES.getDias()).isEqualTo(90);
	}

	@Test
	void setNombreLocal_normalizaNullYTrim() {
		FilterPedidoDTO filtro = new FilterPedidoDTO();
		filtro.setNombreLocal(null);
		assertThat(filtro.getNombreLocal()).isEmpty();

		filtro.setNombreLocal("  pizza  ");
		assertThat(filtro.getNombreLocal()).isEqualTo("pizza");
	}
}
