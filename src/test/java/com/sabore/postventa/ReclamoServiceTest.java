/*
 * Unitario de ReclamoService: ejercita el alta de reclamos (dueño del pedido,
 * pedido en estado reclamable EN_ESPERA/ENVIADO/ENTREGADO, sin duplicados), las
 * consultas para cliente y local, y el cambio de estado con su control de
 * pertenencia. Mockea los repositorios: sin Spring, sin BD.
 */
package com.sabore.postventa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.sabore.enums.EstadoPedido;
import com.sabore.enums.EstadoReclamo;
import com.sabore.exception.LocalNotFoundException;
import com.sabore.exception.PedidoNotFoundException;
import com.sabore.exception.ReclamoNoAplicableException;
import com.sabore.exception.ReclamoNoAutorizadoException;
import com.sabore.exception.ReclamoNotFoundException;
import com.sabore.exception.ReclamoYaExisteException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.pedido.Pedido;
import com.sabore.pedido.PedidoRepository;
import com.sabore.support.ClienteBuilder;
import com.sabore.support.LocalBuilder;
import com.sabore.support.PedidoBuilder;
import com.sabore.support.ReclamoBuilder;
import com.sabore.usuario.NotificacionService;
import com.sabore.usuario.UsuarioRepository;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReclamoServiceTest {

	@Mock private ReclamoRepository reclamoRepository;
	@Mock private UsuarioRepository usuarioRepository;
	@Mock private PedidoRepository pedidoRepository;
	@Mock private LocalRepository localRepository;
	@Mock private NotificacionService notificacionService;

	@InjectMocks private ReclamoService reclamoService;

	private static final String CLIENTE_EMAIL = "cliente@test.com";
	private static final String LOCAL_EMAIL = "local@test.com";
	private static final long CLIENTE_ID = 1L;
	private static final long LOCAL_ID = 10L;
	private static final long PEDIDO_ID = 5L;
	private static final long RECLAMO_ID = 7L;

	private Cliente cliente;
	private Local local;
	private Pedido pedido;

	@BeforeEach
	void setUp() {
		cliente = ClienteBuilder.unCliente().withId(CLIENTE_ID).email(CLIENTE_EMAIL).nombre("Juan").build();
		local = LocalBuilder.unLocal().withId(LOCAL_ID).email(LOCAL_EMAIL).build();
		pedido = PedidoBuilder.unPedido(cliente, local)
				.withId(PEDIDO_ID)
				.estadoPedido(EstadoPedido.ENTREGADO)
				.total(1500f)
				.build();
	}

	// ── createReclamo ──────────────────────────────────────────────────────

	@Test
	void createReclamo_pedidoEntregadoSinReclamoPrevio_guardaYDevuelveResponse() {
		NewReclamoDTO dto = newReclamoDTO(PEDIDO_ID, "faltan productos");
		when(usuarioRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.of(cliente));
		when(pedidoRepository.findByIdAndClienteId(PEDIDO_ID, CLIENTE_ID)).thenReturn(Optional.of(pedido));
		when(reclamoRepository.findByClienteAndPedido(cliente, pedido)).thenReturn(Optional.empty());
		when(reclamoRepository.save(any(Reclamo.class))).thenAnswer(inv -> {
			Reclamo r = inv.getArgument(0);
			ReflectionTestUtils.setField(r, "id", RECLAMO_ID);
			return r;
		});

		ReclamoSimpleResponse response = reclamoService.createReclamo(CLIENTE_EMAIL, dto);

		assertThat(response.getId()).isEqualTo(RECLAMO_ID);
		assertThat(response.getIdPedido()).isEqualTo(PEDIDO_ID);
		assertThat(response.getMotivo()).isEqualTo("faltan productos");
		assertThat(response.getEstadoReclamo()).isEqualTo(EstadoReclamo.EN_ESPERA);
		assertThat(response.getNombreCliente()).isEqualTo("Juan");
		verify(reclamoRepository).save(any(Reclamo.class));
		verify(notificacionService).notifyNuevoReclamoLocal(LOCAL_EMAIL, PEDIDO_ID);
	}

	@Test
	void createReclamo_clienteNoExiste_lanzaUsuarioNotFound() {
		when(usuarioRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> reclamoService.createReclamo(CLIENTE_EMAIL, newReclamoDTO(PEDIDO_ID, "x")))
				.isInstanceOf(UsuarioNotFoundException.class);
		verify(reclamoRepository, never()).save(any());
	}

	@Test
	void createReclamo_pedidoNoEsDelCliente_lanzaPedidoNotFound() {
		when(usuarioRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.of(cliente));
		when(pedidoRepository.findByIdAndClienteId(PEDIDO_ID, CLIENTE_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> reclamoService.createReclamo(CLIENTE_EMAIL, newReclamoDTO(PEDIDO_ID, "x")))
				.isInstanceOf(PedidoNotFoundException.class);
		verify(reclamoRepository, never()).save(any());
	}

	@Test
	void createReclamo_yaExisteReclamoParaElPedido_lanzaReclamoYaExiste() {
		when(usuarioRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.of(cliente));
		when(pedidoRepository.findByIdAndClienteId(PEDIDO_ID, CLIENTE_ID)).thenReturn(Optional.of(pedido));
		when(reclamoRepository.findByClienteAndPedido(cliente, pedido))
				.thenReturn(Optional.of(ReclamoBuilder.unReclamo(cliente, pedido).withId(99L).build()));

		assertThatThrownBy(() -> reclamoService.createReclamo(CLIENTE_EMAIL, newReclamoDTO(PEDIDO_ID, "x")))
				.isInstanceOf(ReclamoYaExisteException.class);
		verify(reclamoRepository, never()).save(any());
	}

	@Test
	void createReclamo_pedidoCanceladoORechazado_lanzaReclamoNoAplicable() {
		Pedido cancelado = PedidoBuilder.unPedido(cliente, local)
				.withId(PEDIDO_ID).estadoPedido(EstadoPedido.CANCELADO).build();
		when(usuarioRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.of(cliente));
		when(pedidoRepository.findByIdAndClienteId(PEDIDO_ID, CLIENTE_ID)).thenReturn(Optional.of(cancelado));
		when(reclamoRepository.findByClienteAndPedido(cliente, cancelado)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> reclamoService.createReclamo(CLIENTE_EMAIL, newReclamoDTO(PEDIDO_ID, "x")))
				.isInstanceOf(ReclamoNoAplicableException.class);
		verify(reclamoRepository, never()).save(any());
	}

	@ParameterizedTest
	@EnumSource(value = EstadoPedido.class, names = {"EN_ESPERA", "ENVIADO", "ENTREGADO"})
	void createReclamo_pedidoEnEsperaEnviadoOEntregado_guardaReclamo(EstadoPedido estado) {
		Pedido reclamable = PedidoBuilder.unPedido(cliente, local)
				.withId(PEDIDO_ID).estadoPedido(estado).build();
		when(usuarioRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.of(cliente));
		when(pedidoRepository.findByIdAndClienteId(PEDIDO_ID, CLIENTE_ID)).thenReturn(Optional.of(reclamable));
		when(reclamoRepository.findByClienteAndPedido(cliente, reclamable)).thenReturn(Optional.empty());
		when(reclamoRepository.save(any(Reclamo.class))).thenAnswer(inv -> {
			Reclamo r = inv.getArgument(0);
			ReflectionTestUtils.setField(r, "id", RECLAMO_ID);
			return r;
		});

		ReclamoSimpleResponse response = reclamoService.createReclamo(CLIENTE_EMAIL, newReclamoDTO(PEDIDO_ID, "x"));

		assertThat(response.getId()).isEqualTo(RECLAMO_ID);
		verify(reclamoRepository).save(any(Reclamo.class));
	}

	// ── getReclamosLocal ───────────────────────────────────────────────────

	@Test
	void getReclamosLocal_localExiste_mapeaPageYPropagaFiltro() {
		Pageable pageable = PageRequest.of(0, 10);
		Reclamo reclamo = ReclamoBuilder.unReclamo(cliente, pedido).withId(RECLAMO_ID).motivo("frío").build();
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(reclamoRepository.findByPedidoLocalId(LOCAL_ID, EstadoReclamo.EN_ESPERA, pageable))
				.thenReturn(new PageImpl<>(List.of(reclamo)));

		Page<ReclamoSimpleResponse> page =
				reclamoService.getReclamosLocal(LOCAL_EMAIL, EstadoReclamo.EN_ESPERA, pageable);

		assertThat(page.getContent()).hasSize(1);
		ReclamoSimpleResponse first = page.getContent().get(0);
		assertThat(first.getId()).isEqualTo(RECLAMO_ID);
		assertThat(first.getIdPedido()).isEqualTo(PEDIDO_ID);
		assertThat(first.getMotivo()).isEqualTo("frío");
		assertThat(first.getNombreCliente()).isEqualTo("Juan");
		verify(reclamoRepository).findByPedidoLocalId(eq(LOCAL_ID), eq(EstadoReclamo.EN_ESPERA), eq(pageable));
	}

	@Test
	void getReclamosLocal_localNoExiste_lanzaLocalNotFound() {
		Pageable pageable = PageRequest.of(0, 10);
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> reclamoService.getReclamosLocal(LOCAL_EMAIL, null, pageable))
				.isInstanceOf(LocalNotFoundException.class);
	}

	// ── getReclamoForCliente ───────────────────────────────────────────────

	@Test
	void getReclamoForCliente_existente_devuelveResponseDetallado() {
		Reclamo reclamo = ReclamoBuilder.unReclamo(cliente, pedido).withId(RECLAMO_ID).motivo("incompleto").build();
		when(usuarioRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.of(cliente));
		when(reclamoRepository.findByIdAndClienteIdWithItems(RECLAMO_ID, CLIENTE_ID)).thenReturn(Optional.of(reclamo));

		ReclamoResponse response = reclamoService.getReclamoForCliente(CLIENTE_EMAIL, RECLAMO_ID);

		assertThat(response.getId()).isEqualTo(RECLAMO_ID);
		assertThat(response.getMotivo()).isEqualTo("incompleto");
		assertThat(response.getEstadoReclamo()).isEqualTo(EstadoReclamo.EN_ESPERA);
		assertThat(response.getIdPedido()).isEqualTo(PEDIDO_ID);
		assertThat(response.getNombreCliente()).isEqualTo("Juan");
		assertThat(response.getTotalPedido()).isEqualTo(1500f);
		assertThat(response.getFechaPedido()).isEqualTo(pedido.getFecha());
		assertThat(response.getItems()).isEmpty();
	}

	@Test
	void getReclamoForCliente_clienteNoExiste_lanzaUsuarioNotFound() {
		when(usuarioRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> reclamoService.getReclamoForCliente(CLIENTE_EMAIL, RECLAMO_ID))
				.isInstanceOf(UsuarioNotFoundException.class);
	}

	@Test
	void getReclamoForCliente_reclamoNoExiste_lanzaReclamoNotFound() {
		when(usuarioRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.of(cliente));
		when(reclamoRepository.findByIdAndClienteIdWithItems(RECLAMO_ID, CLIENTE_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> reclamoService.getReclamoForCliente(CLIENTE_EMAIL, RECLAMO_ID))
				.isInstanceOf(ReclamoNotFoundException.class);
	}

	// ── updateEstadoReclamo ────────────────────────────────────────────────

	@Test
	void updateEstadoReclamo_reclamoDelLocal_cambiaEstado() {
		Reclamo reclamo = ReclamoBuilder.unReclamo(cliente, pedido).withId(RECLAMO_ID).build();
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(reclamoRepository.findById(RECLAMO_ID)).thenReturn(Optional.of(reclamo));

		reclamoService.updateEstadoReclamo(LOCAL_EMAIL, RECLAMO_ID, EstadoReclamo.PROCESADO, "respuesta de prueba");

		assertThat(reclamo.getEstadoReclamo()).isEqualTo(EstadoReclamo.PROCESADO);
	}

	@Test
	void updateEstadoReclamo_localNoExiste_lanzaLocalNotFound() {
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> reclamoService.updateEstadoReclamo(LOCAL_EMAIL, RECLAMO_ID, EstadoReclamo.PROCESADO, "respuesta de prueba"))
				.isInstanceOf(LocalNotFoundException.class);
	}

	@Test
	void updateEstadoReclamo_reclamoNoExiste_lanzaReclamoNotFound() {
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(reclamoRepository.findById(RECLAMO_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> reclamoService.updateEstadoReclamo(LOCAL_EMAIL, RECLAMO_ID, EstadoReclamo.PROCESADO, "respuesta de prueba"))
				.isInstanceOf(ReclamoNotFoundException.class);
	}

	@Test
	void updateEstadoReclamo_reclamoDeOtroLocal_lanzaReclamoNoAutorizado() {
		Local otroLocal = LocalBuilder.unLocal().withId(99L).email(LOCAL_EMAIL).build();
		Reclamo reclamo = ReclamoBuilder.unReclamo(cliente, pedido).withId(RECLAMO_ID).build();
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(otroLocal));
		when(reclamoRepository.findById(RECLAMO_ID)).thenReturn(Optional.of(reclamo));

		assertThatThrownBy(() -> reclamoService.updateEstadoReclamo(LOCAL_EMAIL, RECLAMO_ID, EstadoReclamo.PROCESADO, "respuesta de prueba"))
				.isInstanceOf(ReclamoNoAutorizadoException.class);
		assertThat(reclamo.getEstadoReclamo()).isEqualTo(EstadoReclamo.EN_ESPERA);
	}

	// ── getReclamoForLocal ─────────────────────────────────────────────────

	@Test
	void getReclamoForLocal_existente_devuelveResponseDetallado() {
		Reclamo reclamo = ReclamoBuilder.unReclamo(cliente, pedido).withId(RECLAMO_ID).motivo("tardó").build();
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(reclamoRepository.findByIdAndLocalIdWithItems(RECLAMO_ID, LOCAL_ID)).thenReturn(Optional.of(reclamo));

		ReclamoResponse response = reclamoService.getReclamoForLocal(LOCAL_EMAIL, RECLAMO_ID);

		assertThat(response.getId()).isEqualTo(RECLAMO_ID);
		assertThat(response.getMotivo()).isEqualTo("tardó");
		assertThat(response.getIdPedido()).isEqualTo(PEDIDO_ID);
		assertThat(response.getNombreCliente()).isEqualTo("Juan");
		assertThat(response.getItems()).isEmpty();
	}

	@Test
	void getReclamoForLocal_localNoExiste_lanzaLocalNotFound() {
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> reclamoService.getReclamoForLocal(LOCAL_EMAIL, RECLAMO_ID))
				.isInstanceOf(LocalNotFoundException.class);
	}

	@Test
	void getReclamoForLocal_reclamoNoExiste_lanzaReclamoNotFound() {
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(reclamoRepository.findByIdAndLocalIdWithItems(RECLAMO_ID, LOCAL_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> reclamoService.getReclamoForLocal(LOCAL_EMAIL, RECLAMO_ID))
				.isInstanceOf(ReclamoNotFoundException.class);
	}

	// ── helpers ────────────────────────────────────────────────────────────

	private NewReclamoDTO newReclamoDTO(Long idPedido, String motivo) {
		NewReclamoDTO dto = new NewReclamoDTO();
		dto.idPedido = idPedido;
		dto.motivo = motivo;
		return dto;
	}
}