/*
 * Tests unitarios de PedidoService (CU-C4 Realizar pedido) con dependencias mockeadas.
 * Cubre cálculo de subtotal/envío/cupón/total, estados iniciales según método de pago,
 * confirmación de pago de Mercado Pago y validaciones de dominio. Sin red ni base de datos.
 */
package com.sabore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoPago;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.MetodoPago;
import com.sabore.enums.PeriodoHistorialPedido;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.MetodoPagoNoSoportadoException;
import com.sabore.exception.PagoMercadoPagoException;
import com.sabore.exception.PedidoNotFoundException;
import com.sabore.exception.PlatoNoDisponibleException;
import com.sabore.exception.PlatoNotFoundException;
import com.sabore.exception.UsuarioNoVerificadoException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.pedido.FilterPedidoDTO;
import com.sabore.pedido.NewItemPedidoDTO;
import com.sabore.pedido.NewPedidoDTO;
import com.sabore.pedido.PagoService;
import com.sabore.pedido.Pedido;
import com.sabore.pedido.PedidoPagoResponse;
import com.sabore.pedido.PedidoRepository;
import com.sabore.pedido.PedidoResponse;
import com.sabore.pedido.PedidoService;
import com.sabore.plato.Plato;
import com.sabore.plato.PlatoRepository;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.NotificacionService;
import com.sabore.usuario.RoutingAPIsService;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PedidoServiceTest {

	private static final String EMAIL_CLIENTE = "cliente@test.com";
	private static final long CLIENTE_ID = 1L;
	private static final long LOCAL_ID = 10L;
	private static final long PLATO_ID = 100L;

	@Mock
	private PedidoRepository pedidoRepository;
	@Mock
	private ClienteRepository clienteRepository;
	@Mock
	private LocalRepository localRepository;
	@Mock
	private PlatoRepository platoRepository;
	@Mock
	private RoutingAPIsService routingAPIsService;
	@Mock
	private PagoService pagoService;
	@Mock
	private NotificacionService notificacionService;
	@Mock
	private SimpMessagingTemplate messagingTemplate;

	@InjectMocks
	private PedidoService pedidoService;

	private Cliente cliente;
	private Local local;
	private Plato plato;

	@BeforeEach
	void setUp() {
		cliente = buildCliente(true, 0f);
		local = buildLocal(EstadoLocal.HABILITADO, DisponibilidadLocal.DISPONIBLE,
				Set.of(MetodoPago.EFECTIVO, MetodoPago.MERCADO_PAGO), 10f);
		plato = buildPlato(local, "Milanesa", 100f, true);

		when(clienteRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(Optional.of(cliente));
		when(localRepository.findById(LOCAL_ID)).thenReturn(Optional.of(local));
		when(platoRepository.findByIdAndLocalId(eq(PLATO_ID), eq(LOCAL_ID))).thenReturn(Optional.of(plato));
		when(routingAPIsService.distanciaLinealKm(any(), any())).thenReturn(3.0);

		when(pedidoRepository.save(any(Pedido.class))).thenAnswer(invocation -> {
			Pedido p = invocation.getArgument(0);
			if (p.getId() == null) {
				ReflectionTestUtils.setField(p, "id", 500L);
			}
			return p;
		});

		ReflectionTestUtils.setField(pedidoService, "messagingTemplate", messagingTemplate);
	}

	// ── createPedido: cálculo y estados ───────────────────────────────────────

	@Test
	void createPedido_efectivo_calculaMontosYNaceAprobado() {
		NewPedidoDTO request = newPedido(MetodoPago.EFECTIVO, 2);

		PedidoPagoResponse response = pedidoService.createPedido(EMAIL_CLIENTE, request);

		assertThat(response.estadoPago()).isEqualTo(EstadoPago.APROBADO);
		assertThat(response.estadoPedido()).isEqualTo(EstadoPedido.EN_ESPERA);
		assertThat(response.initPoint()).isNull();

		Pedido guardado = capturarPedidoGuardado();
		assertThat(guardado.getSubtotal()).isEqualTo(200f);   // 100 * 2
		assertThat(guardado.getCostoEnvio()).isEqualTo(30f);  // max(3,1) * 10
		assertThat(guardado.getCuponAplicado()).isZero();
		assertThat(guardado.getTotal()).isEqualTo(230f);      // 200 + 30 - 0

		verify(pagoService, never()).createPreferenciaMercadoPago(any(), any());
		verify(notificacionService).notifyNuevoPedido(eq(local.getEmail()), any());
	}

	@Test
	void createPedido_mercadoPago_quedaPendienteYDevuelveInitPoint() {
		when(pagoService.createPreferenciaMercadoPago(any(Pedido.class), any()))
				.thenReturn("https://mp.test/init-point");
		NewPedidoDTO request = newPedido(MetodoPago.MERCADO_PAGO, 1);

		PedidoPagoResponse response = pedidoService.createPedido(EMAIL_CLIENTE, request);

		assertThat(response.estadoPago()).isEqualTo(EstadoPago.PENDIENTE);
		assertThat(response.estadoPedido()).isEqualTo(EstadoPedido.EN_ESPERA);
		assertThat(response.initPoint()).isEqualTo("https://mp.test/init-point");

		verify(pagoService).createPreferenciaMercadoPago(any(Pedido.class), any());
		// El local todavía no se entera: el pago de MP está pendiente.
		verify(notificacionService, never()).notifyNuevoPedido(any(), any());
	}

	@Test
	void createPedido_costoEnvioTopeadoEn99() {
		when(routingAPIsService.distanciaLinealKm(any(), any())).thenReturn(50.0); // 50 * 10 = 500 > 99
		NewPedidoDTO request = newPedido(MetodoPago.EFECTIVO, 1);

		pedidoService.createPedido(EMAIL_CLIENTE, request);

		assertThat(capturarPedidoGuardado().getCostoEnvio()).isEqualTo(99f);
	}

	@Test
	void createPedido_distanciaMenorAUnKmFacturaUnKm() {
		when(routingAPIsService.distanciaLinealKm(any(), any())).thenReturn(0.2); // max(0.2,1) * 10 = 10
		NewPedidoDTO request = newPedido(MetodoPago.EFECTIVO, 1);

		pedidoService.createPedido(EMAIL_CLIENTE, request);

		assertThat(capturarPedidoGuardado().getCostoEnvio()).isEqualTo(10f);
	}

	@Test
	void createPedido_aplicaCuponYDescuentaSaldoDelCliente() {
		cliente.setCupon(50f);
		NewPedidoDTO request = newPedido(MetodoPago.EFECTIVO, 1); // subtotal 100 + envío 30 = 130

		pedidoService.createPedido(EMAIL_CLIENTE, request);

		Pedido guardado = capturarPedidoGuardado();
		assertThat(guardado.getCuponAplicado()).isEqualTo(50f);
		assertThat(guardado.getTotal()).isEqualTo(80f); // 130 - 50
		assertThat(cliente.getCupon()).isZero();
	}

	@Test
	void createPedido_conPropina_sumaAlTotal() {
		NewPedidoDTO request = new NewPedidoDTO(
				LOCAL_ID, List.of(new NewItemPedidoDTO(PLATO_ID, 2)), MetodoPago.EFECTIVO, 20f, null);

		pedidoService.createPedido(EMAIL_CLIENTE, request);

		Pedido guardado = capturarPedidoGuardado();
		assertThat(guardado.getPropina()).isEqualTo(20f);
		assertThat(guardado.getTotal()).isEqualTo(250f); // 200 + 30 + 20
	}

	@Test
	void createPedido_conPropina_aplicaCuponSobreBaseConPropina() {
		cliente.setCupon(50f);
		NewPedidoDTO request = new NewPedidoDTO(
				LOCAL_ID, List.of(new NewItemPedidoDTO(PLATO_ID, 1)), MetodoPago.EFECTIVO, 20f, null);

		pedidoService.createPedido(EMAIL_CLIENTE, request);

		Pedido guardado = capturarPedidoGuardado();
		assertThat(guardado.getCuponAplicado()).isEqualTo(50f);
		assertThat(guardado.getTotal()).isEqualTo(100f); // 100 + 30 + 20 - 50
	}

	@Test
	void createPedido_conInstrucciones_lasPersiste() {
		NewPedidoDTO request = new NewPedidoDTO(
				LOCAL_ID, List.of(new NewItemPedidoDTO(PLATO_ID, 1)), MetodoPago.EFECTIVO, null, "Sin cebolla");

		pedidoService.createPedido(EMAIL_CLIENTE, request);

		assertThat(capturarPedidoGuardado().getInstrucciones()).isEqualTo("Sin cebolla");
	}

	// ── createPedido: validaciones de dominio ─────────────────────────────────

	@Test
	void createPedido_clienteNoVerificado_lanzaUsuarioNoVerificado() {
		cliente.setVerificado(false);

		assertThatThrownBy(() -> pedidoService.createPedido(EMAIL_CLIENTE, newPedido(MetodoPago.EFECTIVO, 1)))
				.isInstanceOf(UsuarioNoVerificadoException.class);
	}

	@Test
	void createPedido_localInexistente_lanzaUsuarioNotFound() {
		when(localRepository.findById(LOCAL_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> pedidoService.createPedido(EMAIL_CLIENTE, newPedido(MetodoPago.EFECTIVO, 1)))
				.isInstanceOf(UsuarioNotFoundException.class);
	}

	@Test
	void createPedido_localNoHabilitado_lanzaLocalNoHabilitado() {
		local.setEstaHabilitado(EstadoLocal.BLOQUEADO);

		assertThatThrownBy(() -> pedidoService.createPedido(EMAIL_CLIENTE, newPedido(MetodoPago.EFECTIVO, 1)))
				.isInstanceOf(LocalNoHabilitadoException.class);
	}

	@Test
	void createPedido_localNoDisponible_lanzaLocalNoHabilitado() {
		local.setEstaDisponible(DisponibilidadLocal.NO_DISPONIBLE);

		assertThatThrownBy(() -> pedidoService.createPedido(EMAIL_CLIENTE, newPedido(MetodoPago.EFECTIVO, 1)))
				.isInstanceOf(LocalNoHabilitadoException.class);
	}

	@Test
	void createPedido_metodoPagoNoAceptado_lanzaMetodoPagoNoSoportado() {
		local.setMetodosDePago(Set.of(MetodoPago.EFECTIVO));

		assertThatThrownBy(() -> pedidoService.createPedido(EMAIL_CLIENTE, newPedido(MetodoPago.MERCADO_PAGO, 1)))
				.isInstanceOf(MetodoPagoNoSoportadoException.class);
	}

	@Test
	void createPedido_platoInexistente_lanzaPlatoNotFound() {
		when(platoRepository.findByIdAndLocalId(eq(PLATO_ID), eq(LOCAL_ID))).thenReturn(Optional.empty());

		assertThatThrownBy(() -> pedidoService.createPedido(EMAIL_CLIENTE, newPedido(MetodoPago.EFECTIVO, 1)))
				.isInstanceOf(PlatoNotFoundException.class);
	}

	@Test
	void createPedido_platoNoDisponible_lanzaPlatoNoDisponible() {
		plato.setEstaDisponible(false);

		assertThatThrownBy(() -> pedidoService.createPedido(EMAIL_CLIENTE, newPedido(MetodoPago.EFECTIVO, 1)))
				.isInstanceOf(PlatoNoDisponibleException.class);
	}

	// ── confirmarPagoMercadoPago ──────────────────────────────────────────────

	@Test
	void confirmarPago_aprobado_dejaEnEsperaYNotificaLocal() {
		Pedido pedido = pedidoMercadoPagoPendiente();
		when(pedidoRepository.findByIdAndClienteId(pedido.getId(), CLIENTE_ID)).thenReturn(Optional.of(pedido));
		when(pagoService.validarPagoMercadoPago(eq("123"), eq(pedido))).thenReturn(EstadoPago.APROBADO);

		PedidoResponse response = pedidoService.confirmarPagoMercadoPago(EMAIL_CLIENTE, pedido.getId(), "123");

		assertThat(response.estadoPago()).isEqualTo(EstadoPago.APROBADO);
		assertThat(response.estadoPedido()).isEqualTo(EstadoPedido.EN_ESPERA);
		assertThat(pedido.getMercadoPagoPaymentId()).isEqualTo("123");
		verify(notificacionService).notifyNuevoPedido(eq(local.getEmail()), eq(pedido.getId()));
	}

	@Test
	void confirmarPago_rechazado_marcaRechazadoYNoNotifica() {
		Pedido pedido = pedidoMercadoPagoPendiente();
		when(pedidoRepository.findByIdAndClienteId(pedido.getId(), CLIENTE_ID)).thenReturn(Optional.of(pedido));
		when(pagoService.validarPagoMercadoPago(eq("123"), eq(pedido))).thenReturn(EstadoPago.RECHAZADO);

		PedidoResponse response = pedidoService.confirmarPagoMercadoPago(EMAIL_CLIENTE, pedido.getId(), "123");

		assertThat(response.estadoPago()).isEqualTo(EstadoPago.RECHAZADO);
		verify(notificacionService, never()).notifyNuevoPedido(any(), any());
	}

	@Test
	void confirmarPago_segundaLlamadaPagoYaAprobado_noRenotifica() {
		Pedido pedido = pedidoMercadoPagoPendiente();
		when(pedidoRepository.findByIdAndClienteId(pedido.getId(), CLIENTE_ID)).thenReturn(Optional.of(pedido));
		when(pagoService.validarPagoMercadoPago(eq("123"), eq(pedido))).thenReturn(EstadoPago.APROBADO);

		// Dos confirmaciones seguidas (p. ej. recarga de la página de éxito) sin que el pedido avance.
		pedidoService.confirmarPagoMercadoPago(EMAIL_CLIENTE, pedido.getId(), "123");
		pedidoService.confirmarPagoMercadoPago(EMAIL_CLIENTE, pedido.getId(), "123");

		assertThat(pedido.getEstadoPedido()).isEqualTo(EstadoPedido.EN_ESPERA);
		// La notificación al local se envía una sola vez, no en la segunda llamada.
		verify(notificacionService, times(1)).notifyNuevoPedido(eq(local.getEmail()), eq(pedido.getId()));
	}

	@Test
	void confirmarPago_segundaLlamadaConPedidoAvanzado_noRevierteNiRenotifica() {
		Pedido pedido = pedidoMercadoPagoPendiente();
		when(pedidoRepository.findByIdAndClienteId(pedido.getId(), CLIENTE_ID)).thenReturn(Optional.of(pedido));
		when(pagoService.validarPagoMercadoPago(eq("123"), eq(pedido))).thenReturn(EstadoPago.APROBADO);

		// 1ª llamada: aprueba, deja EN_ESPERA y notifica al local.
		pedidoService.confirmarPagoMercadoPago(EMAIL_CLIENTE, pedido.getId(), "123");
		// El local acepta/envía el pedido entre llamadas.
		pedido.setEstadoPedido(EstadoPedido.ENVIADO);

		// 2ª llamada: MP sigue devolviendo APROBADO, pero el pedido ya avanzó.
		PedidoResponse response = pedidoService.confirmarPagoMercadoPago(EMAIL_CLIENTE, pedido.getId(), "123");

		assertThat(response.estadoPedido()).isEqualTo(EstadoPedido.ENVIADO);
		assertThat(pedido.getEstadoPedido()).isEqualTo(EstadoPedido.ENVIADO);
		verify(notificacionService, times(1)).notifyNuevoPedido(eq(local.getEmail()), eq(pedido.getId()));
	}

	@Test
	void confirmarPago_pedidoCancelado_noReviveAEnEspera() {
		Pedido pedido = pedidoMercadoPagoPendiente();
		pedido.setEstadoPedido(EstadoPedido.CANCELADO);
		when(pedidoRepository.findByIdAndClienteId(pedido.getId(), CLIENTE_ID)).thenReturn(Optional.of(pedido));
		when(pagoService.validarPagoMercadoPago(eq("123"), eq(pedido))).thenReturn(EstadoPago.APROBADO);

		PedidoResponse response = pedidoService.confirmarPagoMercadoPago(EMAIL_CLIENTE, pedido.getId(), "123");

		assertThat(response.estadoPedido()).isEqualTo(EstadoPedido.CANCELADO);
		assertThat(pedido.getEstadoPedido()).isEqualTo(EstadoPedido.CANCELADO);
		verify(notificacionService, never()).notifyNuevoPedido(any(), any());
	}

	@Test
	void confirmarPago_pedidoNoEsDeMercadoPago_lanzaPagoMercadoPago() {
		Pedido pedido = new Pedido(cliente, local, MetodoPago.EFECTIVO);
		ReflectionTestUtils.setField(pedido, "id", 700L);
		when(pedidoRepository.findByIdAndClienteId(700L, CLIENTE_ID)).thenReturn(Optional.of(pedido));

		assertThatThrownBy(() -> pedidoService.confirmarPagoMercadoPago(EMAIL_CLIENTE, 700L, "123"))
				.isInstanceOf(PagoMercadoPagoException.class);
		verify(pagoService, never()).validarPagoMercadoPago(any(), any());
	}

	@Test
	void confirmarPago_pedidoInexistente_lanzaPedidoNotFound() {
		when(pedidoRepository.findByIdAndClienteId(anyLong(), eq(CLIENTE_ID))).thenReturn(Optional.empty());

		assertThatThrownBy(() -> pedidoService.confirmarPagoMercadoPago(EMAIL_CLIENTE, 999L, "123"))
				.isInstanceOf(PedidoNotFoundException.class);
	}

	// ── getPedido / getPedidosByFilter ────────────────────────────────────────

	@Test
	void getPedido_existente_devuelveDetalle() {
		Pedido pedido = pedidoMercadoPagoPendiente();
		when(pedidoRepository.findByIdAndClienteId(pedido.getId(), CLIENTE_ID)).thenReturn(Optional.of(pedido));

		PedidoResponse response = pedidoService.getPedido(EMAIL_CLIENTE, pedido.getId());

		assertThat(response.id()).isEqualTo(pedido.getId());
		assertThat(response.localId()).isEqualTo(LOCAL_ID);
	}

	@Test
	void getPedido_inexistente_lanzaPedidoNotFound() {
		when(pedidoRepository.findByIdAndClienteId(anyLong(), eq(CLIENTE_ID))).thenReturn(Optional.empty());

		assertThatThrownBy(() -> pedidoService.getPedido(EMAIL_CLIENTE, 404L))
				.isInstanceOf(PedidoNotFoundException.class);
	}

	@Test
	void getPedidosByFilter_propagaEstadoYMapeaResultados() {
		Pedido pedido = pedidoMercadoPagoPendiente();
		Pageable pageable = PageRequest.of(0, 20);
		when(pedidoRepository.findByClienteWithFilters(
						eq(CLIENTE_ID), eq(EstadoPedido.EN_ESPERA), isNull(), eq(""), eq(pageable)))
				.thenReturn(new PageImpl<>(List.of(pedido)));

		Page<PedidoResponse> responses =
				pedidoService.getPedidosByFilter(EMAIL_CLIENTE, filtroConEstado(EstadoPedido.EN_ESPERA), pageable);

		assertThat(responses.getContent()).hasSize(1);
		assertThat(responses.getContent().get(0).id()).isEqualTo(pedido.getId());
		verify(pedidoRepository)
				.findByClienteWithFilters(eq(CLIENTE_ID), eq(EstadoPedido.EN_ESPERA), isNull(), eq(""), eq(pageable));
	}

	@Test
	void getPedidosByFilter_filtroNulo_usaCriteriosVacios() {
		Pageable pageable = PageRequest.of(0, 20);
		when(pedidoRepository.findByClienteWithFilters(
						eq(CLIENTE_ID), isNull(), isNull(), eq(""), eq(pageable)))
				.thenReturn(new PageImpl<>(List.of()));

		Page<PedidoResponse> responses = pedidoService.getPedidosByFilter(EMAIL_CLIENTE, null, pageable);

		assertThat(responses.getContent()).isEmpty();
		verify(pedidoRepository)
				.findByClienteWithFilters(eq(CLIENTE_ID), isNull(), isNull(), eq(""), eq(pageable));
	}

	@Test
	void getPedidosByFilter_propagaPeriodoYNombreLocal() {
		Pageable pageable = PageRequest.of(1, 10);
		FilterPedidoDTO filtro = new FilterPedidoDTO();
		filtro.setPeriodo(PeriodoHistorialPedido.ULTIMO_MES);
		filtro.setNombreLocal("pizza");

		when(pedidoRepository.findByClienteWithFilters(
						eq(CLIENTE_ID), isNull(), any(Instant.class), eq("pizza"), eq(pageable)))
				.thenReturn(new PageImpl<>(List.of()));

		pedidoService.getPedidosByFilter(EMAIL_CLIENTE, filtro, pageable);

		verify(pedidoRepository)
				.findByClienteWithFilters(eq(CLIENTE_ID), isNull(), any(Instant.class), eq("pizza"), eq(pageable));
	}

	// ── Helpers ───────────────────────────────────────────────────────────────

	private NewPedidoDTO newPedido(MetodoPago metodoPago, int cantidad) {
		return new NewPedidoDTO(
				LOCAL_ID, List.of(new NewItemPedidoDTO(PLATO_ID, cantidad)), metodoPago, null, null);
	}

	private Pedido capturarPedidoGuardado() {
		org.mockito.ArgumentCaptor<Pedido> captor = org.mockito.ArgumentCaptor.forClass(Pedido.class);
		verify(pedidoRepository, times(1)).save(captor.capture());
		return captor.getValue();
	}

	private Pedido pedidoMercadoPagoPendiente() {
		Pedido pedido = new Pedido(cliente, local, MetodoPago.MERCADO_PAGO);
		pedido.agregarItem(new com.sabore.pedido.ItemPedido(plato, 1, 100f));
		pedido.setSubtotal(100f);
		pedido.setCostoEnvio(30f);
		pedido.setTotal(130f);
		pedido.setEstadoPedido(EstadoPedido.EN_ESPERA);
		pedido.setEstadoPago(EstadoPago.PENDIENTE);
		ReflectionTestUtils.setField(pedido, "id", 600L);
		return pedido;
	}

	private static FilterPedidoDTO filtroConEstado(EstadoPedido estadoPedido) {
		FilterPedidoDTO filtro = new FilterPedidoDTO();
		filtro.setEstadoPedido(estadoPedido);
		return filtro;
	}

	private Cliente buildCliente(boolean verificado, float cupon) {
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		direccion.setLat(-34.90);
		direccion.setLon(-56.16);
		Cliente c = new Cliente(
				EMAIL_CLIENTE, "$2a$10$dummyhash", "Juan", "Pérez", 12345678L,
				direccion, LocalDate.of(1990, 1, 1), verificado);
		c.setCupon(cupon);
		ReflectionTestUtils.setField(c, "id", CLIENTE_ID);
		return c;
	}

	private Local buildLocal(
			EstadoLocal habilitado, DisponibilidadLocal disponible, Set<MetodoPago> metodos, float precioKM) {
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "Rivera", 200, 2);
		direccion.setLat(-34.91);
		direccion.setLon(-56.17);
		Local l = new Local(
				"local@test.com", "$2a$10$dummyhash", "LocalTest", direccion,
				"Razon Social", "123456789012", "BROU", "12345678", metodos, 5, precioKM);
		l.setEstaHabilitado(habilitado);
		l.setEstaDisponible(disponible);
		ReflectionTestUtils.setField(l, "id", LOCAL_ID);
		return l;
	}

	private Plato buildPlato(Local local, String nombre, float precio, boolean disponible) {
		Plato p = new Plato(local, nombre, "Descripción", precio);
		p.setEstaDisponible(disponible);
		ReflectionTestUtils.setField(p, "id", PLATO_ID);
		return p;
	}
}
