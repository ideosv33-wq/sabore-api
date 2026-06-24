/*
 * Tests unitarios de ReclamoService con dependencias mockeadas.
 * Cubre listado del cliente y propagación de filtros sin base de datos.
 */
package com.sabore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.sabore.enums.Departamento;
import com.sabore.enums.EstadoReclamo;
import com.sabore.enums.MetodoPago;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.pedido.Pedido;
import com.sabore.pedido.PedidoRepository;
import com.sabore.postventa.Reclamo;
import com.sabore.postventa.ReclamoRepository;
import com.sabore.postventa.ReclamoService;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.UsuarioRepository;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@ExtendWith(MockitoExtension.class)
class ReclamoServiceTest {

	private static final String EMAIL_CLIENTE = "cliente@test.com";
	private static final long CLIENTE_ID = 1L;
	private static final long PEDIDO_ID = 50L;

	@Mock
	private ReclamoRepository reclamoRepository;

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private PedidoRepository pedidoRepository;

	@Mock
	private LocalRepository localRepository;

	@InjectMocks
	private ReclamoService reclamoService;

	private Cliente cliente;
	private Pedido pedido;

	@BeforeEach
	void setUp() {
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		cliente = new Cliente(
				EMAIL_CLIENTE,
				"$2a$10$dummy",
				"Juan",
				"Pérez",
				12345678L,
				direccion,
				java.time.LocalDate.of(1990, 1, 1),
				true);
		ReflectionTestUtils.setField(cliente, "id", CLIENTE_ID);

		Local local = new Local(
				"local@test.com",
				"$2a$10$dummy",
				"LocalTest",
				direccion,
				"Razon",
				"123456789012",
				"BROU",
				"12345678",
				java.util.Set.of(MetodoPago.EFECTIVO),
				5,
				10f);
		ReflectionTestUtils.setField(local, "id", 2L);

		pedido = new Pedido(cliente, local, MetodoPago.EFECTIVO);
		ReflectionTestUtils.setField(pedido, "id", PEDIDO_ID);
	}

	@Test
	void getReclamosCliente_devuelvePaginaMapeada() {
		Pageable pageable = PageRequest.of(0, 20);
		Reclamo reclamo = new Reclamo(cliente, pedido, "Pedido incompleto", "");
		ReflectionTestUtils.setField(reclamo, "id", 10L);

		when(usuarioRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(java.util.Optional.of(cliente));
		when(reclamoRepository.findByClienteId(CLIENTE_ID, null, pageable))
				.thenReturn(new PageImpl<>(List.of(reclamo)));

		var responses = reclamoService.getReclamosCliente(EMAIL_CLIENTE, null, pageable);

		assertThat(responses.getContent()).hasSize(1);
		assertThat(responses.getContent().get(0).getId()).isEqualTo(10L);
		assertThat(responses.getContent().get(0).getIdPedido()).isEqualTo(PEDIDO_ID);
		assertThat(responses.getContent().get(0).getMotivo()).isEqualTo("Pedido incompleto");
		assertThat(responses.getContent().get(0).getEstadoReclamo()).isEqualTo(EstadoReclamo.EN_ESPERA);
		verify(reclamoRepository).findByClienteId(CLIENTE_ID, null, pageable);
	}

	@Test
	void getReclamosCliente_propagaFiltroEstado() {
		Pageable pageable = PageRequest.of(0, 10);
		when(usuarioRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(java.util.Optional.of(cliente));
		when(reclamoRepository.findByClienteId(CLIENTE_ID, EstadoReclamo.PROCESADO, pageable))
				.thenReturn(new PageImpl<>(List.of()));

		reclamoService.getReclamosCliente(EMAIL_CLIENTE, EstadoReclamo.PROCESADO, pageable);

		verify(reclamoRepository).findByClienteId(eq(CLIENTE_ID), eq(EstadoReclamo.PROCESADO), eq(pageable));
	}

	@Test
	void getReclamosCliente_clienteInexistente_lanzaUsuarioNotFound() {
		when(usuarioRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(java.util.Optional.empty());

		assertThatThrownBy(() -> reclamoService.getReclamosCliente(EMAIL_CLIENTE, null, PageRequest.of(0, 20)))
				.isInstanceOf(UsuarioNotFoundException.class);
	}
}
