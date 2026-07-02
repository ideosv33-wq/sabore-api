/*
 * Tests de integración (MockMvc standalone) de PedidoLocalController: binding de filtros
 * (periodo/estado/paginado), cambio de estado (accept/reject) y extracción del
 * @AuthenticationPrincipal. PedidoService mockeado.
 */
package com.sabore.pedido;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.sabore.enums.EstadoPedido;
import com.sabore.enums.PeriodoHistorialPedido;
import com.sabore.exception.GlobalExceptionHandler;

@ExtendWith(MockitoExtension.class)
class PedidoLocalControllerTest {

	private static final String LOCAL_EMAIL = "local@sabore.com";

	@Mock
	private PedidoService pedidoService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		SecurityContextHolder.getContext().setAuthentication(
				new TestingAuthenticationToken(LOCAL_EMAIL, "cred", "ROLE_LOCAL"));
		mockMvc = MockMvcBuilders.standaloneSetup(new PedidoLocalController(pedidoService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
				.build();
	}

	@AfterEach
	void tearDown() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void getPedidos_conPeriodoYEstado_devuelve200YDelegaConFiltroYPageable() throws Exception {
		PedidoLocalResponse resp = new PedidoLocalResponse(
				1L, 5L, "Juan", "juan@x.com", null, null, List.of(),
				100f, 20f, 0f, 0f, null, 120f, null, EstadoPedido.EN_ESPERA, null);
		when(pedidoService.getPedidosLocalByFilter(eq(LOCAL_EMAIL), any(FilterPedidoDTO.class), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(resp), PageRequest.of(0, 10), 1));

		mockMvc.perform(get("/locales/yo/pedidos")
						.param("periodo", "ULTIMA_SEMANA")
						.param("estadoPedido", "EN_ESPERA")
						.param("page", "0")
						.param("size", "10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(1));

		ArgumentCaptor<FilterPedidoDTO> filtroCap = ArgumentCaptor.forClass(FilterPedidoDTO.class);
		ArgumentCaptor<Pageable> pageCap = ArgumentCaptor.forClass(Pageable.class);
		verify(pedidoService).getPedidosLocalByFilter(eq(LOCAL_EMAIL), filtroCap.capture(), pageCap.capture());
		org.assertj.core.api.Assertions.assertThat(filtroCap.getValue().getPeriodo())
				.isEqualTo(PeriodoHistorialPedido.ULTIMA_SEMANA);
		org.assertj.core.api.Assertions.assertThat(filtroCap.getValue().getEstadoPedido())
				.isEqualTo(EstadoPedido.EN_ESPERA);
		org.assertj.core.api.Assertions.assertThat(pageCap.getValue().getPageNumber()).isZero();
		org.assertj.core.api.Assertions.assertThat(pageCap.getValue().getPageSize()).isEqualTo(10);
	}

	@Test
	void getPedidoId_existente_devuelve200() throws Exception {
		when(pedidoService.getPedidoLocal(LOCAL_EMAIL, 1L))
				.thenReturn(new PedidoLocalResponse(
						1L, 5L, "Juan", "juan@x.com", null, null, List.of(),
						100f, 20f, 0f, 0f, null, 120f, null, EstadoPedido.EN_ESPERA, null));

		mockMvc.perform(get("/locales/yo/pedidos/{id}", 1L))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1));
	}

	@Test
	void acceptPedido_devuelve200YDelegaConDemora() throws Exception {
		mockMvc.perform(post("/locales/yo/pedidos/{id}/accept", 1L).param("demoraEstimada", "30"))
				.andExpect(status().isOk());

		verify(pedidoService).acceptPedido(LOCAL_EMAIL, 1L, 30L);
	}

	@Test
	void rejectPedido_devuelve200YDelega() throws Exception {
		mockMvc.perform(post("/locales/yo/pedidos/{id}/reject", 1L))
				.andExpect(status().isOk());

		verify(pedidoService).rejectPedido(LOCAL_EMAIL, 1L);
	}
}
