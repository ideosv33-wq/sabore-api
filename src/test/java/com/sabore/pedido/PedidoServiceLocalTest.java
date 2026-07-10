/*
 * Tests unitarios de PedidoService — flujos del lado LOCAL/operativo y validadores.
 * Cubre accept/reject/confirmarEntrega/cancelar, getPedidoLocal, validar*, generación de comprobante PDF,
 * rechazos en lote y bordes de createPedido/confirmarPago. Sin red ni base de datos.
 */
package com.sabore.pedido;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.sabore.socket.FcmMensajeDTO;
import com.sabore.socket.FcmService;
import com.sabore.usuario.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.MetodoPago;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.LocalNotFoundException;
import com.sabore.exception.PagoNoAprobadoException;
import com.sabore.exception.PedidoEstadoInvalidoException;
import com.sabore.exception.PedidoNoCancelableException;
import com.sabore.exception.PedidoNotFoundException;
import com.sabore.exception.UsuarioBloqueadoException;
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
class PedidoServiceLocalTest {

	private static final String EMAIL_CLIENTE = "cliente@test.com";
	private static final String EMAIL_LOCAL = "local@test.com";
	private static final long CLIENTE_ID = 1L;
	private static final long LOCAL_ID = 10L;
	private static final long LOCAL_AJENO_ID = 11L;
	private static final long PLATO_ID = 100L;
	private static final long PEDIDO_ID = 600L;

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
	private UsuarioRepository usuarioRepository;
	@Mock
	private FcmService fcmService;
	@Mock
	private SimpMessagingTemplate messagingTemplate;

	private PedidoService pedidoService;

	private Cliente cliente;
	private Local local;
	private Plato plato;

	@BeforeEach
	void setUp() {
		cliente = buildCliente(true, 0f);
		local = buildLocal(LOCAL_ID, EstadoLocal.HABILITADO, DisponibilidadLocal.DISPONIBLE, 10f);
		plato = buildPlato(local, "Milanesa", 100f);

		pedidoService = new PedidoService(
				pedidoRepository, clienteRepository, localRepository,
				platoRepository, routingAPIsService, pagoService, notificacionService, usuarioRepository, fcmService);
		ReflectionTestUtils.setField(pedidoService, "messagingTemplate", messagingTemplate);

		when(localRepository.findByEmail(EMAIL_LOCAL)).thenReturn(Optional.of(local));
		when(clienteRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(Optional.of(cliente));
		when(localRepository.findById(LOCAL_ID)).thenReturn(Optional.of(local));
		when(platoRepository.findByIdAndLocalId(eq(PLATO_ID), eq(LOCAL_ID))).thenReturn(Optional.of(plato));
		when(routingAPIsService.distanciaLinealKm(any(), any())).thenReturn(3.0);
		when(pedidoRepository.save(any(Pedido.class))).thenAnswer(invocation -> {
			Pedido p = invocation.getArgument(0);
			if (p.getId() == null) {
				ReflectionTestUtils.setField(p, "id", PEDIDO_ID);
			}
			return p;
		});
	}

	// ── validarLocal ───────────────────────────────────────────────────────────

	@Test
	void validarLocal_usuarioBloqueado_lanzaUsuarioBloqueado() {
		local.setEstado(EstadoUsuario.BLOQUEADO);

		assertThatThrownBy(() -> pedidoService.validarLocal(local))
				.isInstanceOf(UsuarioBloqueadoException.class);
	}

	@Test
	void validarLocal_estadoLocalNoHabilitado_lanzaLocalNoHabilitado() {
		local.setEstaHabilitado(EstadoLocal.BLOQUEADO);

		assertThatThrownBy(() -> pedidoService.validarLocal(local))
				.isInstanceOf(LocalNoHabilitadoException.class);
	}

	@Test
	void validarLocal_noDisponible_lanzaLocalNoHabilitado() {
		local.setEstaDisponible(DisponibilidadLocal.NO_DISPONIBLE);

		assertThatThrownBy(() -> pedidoService.validarLocal(local))
				.isInstanceOf(LocalNoHabilitadoException.class);
	}

	// ── validarPedido ──────────────────────────────────────────────────────────

	@Test
	void validarPedido_estadoNoEnEspera_lanzaPedidoEstadoInvalido() {
		Pedido pedido = pedidoEfectivoAprobado();
		pedido.setEstadoPedido(EstadoPedido.ENVIADO);

		assertThatThrownBy(() -> pedidoService.validarPedido(pedido))
				.isInstanceOf(PedidoEstadoInvalidoException.class);
	}

	@Test
	void validarPedido_pagoNoAprobado_lanzaPagoNoAprobado() {
		Pedido pedido = pedidoEfectivoAprobado();
		pedido.setEstadoPago(EstadoPago.PENDIENTE);

		assertThatThrownBy(() -> pedidoService.validarPedido(pedido))
				.isInstanceOf(PagoNoAprobadoException.class);
	}

	// ── acceptPedido ───────────────────────────────────────────────────────────

	@Test
	void acceptPedido_happyPath_pasaAEnviadoYEnviaComprobanteYWs() throws Exception {
		Pedido pedido = pedidoEfectivoAprobado();
		when(pedidoRepository.findByIdAndLocalId(PEDIDO_ID, LOCAL_ID)).thenReturn(Optional.of(pedido));

		pedidoService.acceptPedido(EMAIL_LOCAL, PEDIDO_ID, 30L);

		assertThat(pedido.getEstadoPedido()).isEqualTo(EstadoPedido.ENVIADO);
		assertThat(pedido.getFechaEntregaEstimada()).isNotNull();
		verify(notificacionService).enviarComprobanteCompra(eq(cliente.getEmail()), any(byte[].class), eq(PEDIDO_ID), eq(30L));
		verify(messagingTemplate).convertAndSend(eq("/topic/pedido/" + PEDIDO_ID), any(PedidoEstadoUpdate.class));

		org.mockito.ArgumentCaptor<FcmMensajeDTO> fcmCaptor = org.mockito.ArgumentCaptor.forClass(FcmMensajeDTO.class);
		verify(fcmService).enviarNotificacionPedido(fcmCaptor.capture());
		assertThat(fcmCaptor.getValue().data())
				.containsEntry("pedidoId", String.valueOf(PEDIDO_ID))
				.containsEntry("estadoPedido", EstadoPedido.ENVIADO.name());
	}

	@Test
	void acceptPedido_estadoInvalido_lanzaYNoEnviaWs() throws Exception {
		Pedido pedido = pedidoEfectivoAprobado();
		pedido.setEstadoPedido(EstadoPedido.ENVIADO);
		when(pedidoRepository.findByIdAndLocalId(PEDIDO_ID, LOCAL_ID)).thenReturn(Optional.of(pedido));

		assertThatThrownBy(() -> pedidoService.acceptPedido(EMAIL_LOCAL, PEDIDO_ID, 30L))
				.isInstanceOf(PedidoEstadoInvalidoException.class);
		verify(messagingTemplate, never()).convertAndSend(any(String.class), any(PedidoEstadoUpdate.class));
		verify(notificacionService, never()).enviarComprobanteCompra(any(), any(), any(), anyLong());
	}

	@Test
	void acceptPedido_pagoNoAprobado_lanzaPagoNoAprobado() {
		Pedido pedido = pedidoEfectivoAprobado();
		pedido.setEstadoPago(EstadoPago.PENDIENTE);
		when(pedidoRepository.findByIdAndLocalId(PEDIDO_ID, LOCAL_ID)).thenReturn(Optional.of(pedido));

		assertThatThrownBy(() -> pedidoService.acceptPedido(EMAIL_LOCAL, PEDIDO_ID, 30L))
				.isInstanceOf(PagoNoAprobadoException.class);
	}

	@Test
	void acceptPedido_falloComprobante_continuaYEnviaWs() throws Exception {
		Pedido pedido = pedidoEfectivoAprobado();
		when(pedidoRepository.findByIdAndLocalId(PEDIDO_ID, LOCAL_ID)).thenReturn(Optional.of(pedido));
		doThrow(new RuntimeException("mail caído")).when(notificacionService)
				.enviarComprobanteCompra(any(), any(), any(), anyLong());

		pedidoService.acceptPedido(EMAIL_LOCAL, PEDIDO_ID, 30L);

		assertThat(pedido.getEstadoPedido()).isEqualTo(EstadoPedido.ENVIADO);
		verify(messagingTemplate).convertAndSend(eq("/topic/pedido/" + PEDIDO_ID), any(PedidoEstadoUpdate.class));
	}

	// ── rejectPedido ───────────────────────────────────────────────────────────

	@Test
	void rejectPedido_happyPath_reembolsaTotalYNotificaYWs() {
		Pedido pedido = pedidoEfectivoAprobado();
		pedido.setTotal(230f);
		pedido.setCuponAplicado(0f);
		when(pedidoRepository.findByIdAndLocalId(PEDIDO_ID, LOCAL_ID)).thenReturn(Optional.of(pedido));

		pedidoService.rejectPedido(EMAIL_LOCAL, PEDIDO_ID);

		assertThat(pedido.getEstadoPedido()).isEqualTo(EstadoPedido.RECHAZADO);
		assertThat(cliente.getCupon()).isEqualTo(230f);
		verify(notificacionService).notifyClientePedidosCanceladosPorLocal(eq(cliente.getEmail()), eq(230f));
		verify(messagingTemplate).convertAndSend(eq("/topic/pedido/600"), any(PedidoEstadoUpdate.class));

		org.mockito.ArgumentCaptor<FcmMensajeDTO> fcmCaptor = org.mockito.ArgumentCaptor.forClass(FcmMensajeDTO.class);
		verify(fcmService).enviarNotificacionPedido(fcmCaptor.capture());
		assertThat(fcmCaptor.getValue().data())
				.containsEntry("pedidoId", String.valueOf(PEDIDO_ID))
				.containsEntry("estadoPedido", EstadoPedido.RECHAZADO.name());
	}

	@Test
	void rejectPedido_clienteBloqueado_lanzaYNoMutaCuponNiEstado() {
		Pedido pedido = pedidoEfectivoAprobado();
		pedido.setTotal(230f);
		cliente.setEstado(EstadoUsuario.BLOQUEADO);
		when(pedidoRepository.findByIdAndLocalId(PEDIDO_ID, LOCAL_ID)).thenReturn(Optional.of(pedido));

		assertThatThrownBy(() -> pedidoService.rejectPedido(EMAIL_LOCAL, PEDIDO_ID))
				.isInstanceOf(UsuarioBloqueadoException.class);
		assertThat(pedido.getEstadoPedido()).isEqualTo(EstadoPedido.EN_ESPERA);
		assertThat(cliente.getCupon()).isZero();
		verify(notificacionService, never()).notifyClientePedidosCanceladosPorLocal(any(), anyFloat());
	}

	@Test
	void rejectPedido_conCuponAplicado_reembolsaTotalMasCuponAplicado() {
		Pedido pedido = pedidoEfectivoAprobado();
		pedido.setTotal(180f);
		pedido.setCuponAplicado(50f);
		when(pedidoRepository.findByIdAndLocalId(PEDIDO_ID, LOCAL_ID)).thenReturn(Optional.of(pedido));

		pedidoService.rejectPedido(EMAIL_LOCAL, PEDIDO_ID);

		assertThat(cliente.getCupon()).isEqualTo(230f);
		verify(notificacionService).notifyClientePedidosCanceladosPorLocal(eq(cliente.getEmail()), eq(230f));
	}

	// ── confirmarEntrega ───────────────────────────────────────────────────────

	@Test
	void confirmarEntrega_happyPath_pasaAEntregado() {
		Pedido pedido = pedidoEnEstado(EstadoPedido.ENVIADO, EstadoPago.APROBADO);
		when(clienteRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(Optional.of(cliente));
		when(pedidoRepository.findById(PEDIDO_ID)).thenReturn(Optional.of(pedido));

		pedidoService.confirmarEntrega(PEDIDO_ID, EMAIL_CLIENTE);

		assertThat(pedido.getEstadoPedido()).isEqualTo(EstadoPedido.ENTREGADO);
	}

	@Test
	void confirmarEntrega_estadoNoEnviado_lanzaPedidoEstadoInvalido() {
		Pedido pedido = pedidoEnEstado(EstadoPedido.EN_ESPERA, EstadoPago.APROBADO);
		when(clienteRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(Optional.of(cliente));
		when(pedidoRepository.findById(PEDIDO_ID)).thenReturn(Optional.of(pedido));

		assertThatThrownBy(() -> pedidoService.confirmarEntrega(PEDIDO_ID, EMAIL_CLIENTE))
				.isInstanceOf(PedidoEstadoInvalidoException.class);
		assertThat(pedido.getEstadoPedido()).isEqualTo(EstadoPedido.EN_ESPERA);
	}

	@Test
	void confirmarEntrega_clienteBloqueado_lanzaYNoCambiaEstado() {
		Pedido pedido = pedidoEnEstado(EstadoPedido.ENVIADO, EstadoPago.APROBADO);
		cliente.setEstado(EstadoUsuario.BLOQUEADO);
		when(clienteRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(Optional.of(cliente));
		when(pedidoRepository.findById(PEDIDO_ID)).thenReturn(Optional.of(pedido));

		assertThatThrownBy(() -> pedidoService.confirmarEntrega(PEDIDO_ID, EMAIL_CLIENTE))
				.isInstanceOf(UsuarioBloqueadoException.class);
		assertThat(pedido.getEstadoPedido()).isEqualTo(EstadoPedido.ENVIADO);
	}

	// ── cancelarPedido ─────────────────────────────────────────────────────────

	@Test
	void cancelarPedido_happyPath_pasaACanceladoReembolsaYNotifica() {
		Pedido pedido = pedidoEfectivoAprobado();
		pedido.setTotal(230f);
		pedido.setCuponAplicado(0f);
		when(clienteRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(Optional.of(cliente));
		when(pedidoRepository.findByIdAndClienteId(PEDIDO_ID, CLIENTE_ID)).thenReturn(Optional.of(pedido));

		pedidoService.cancelarPedido(EMAIL_CLIENTE, PEDIDO_ID);

		assertThat(pedido.getEstadoPedido()).isEqualTo(EstadoPedido.CANCELADO);
		assertThat(cliente.getCupon()).isEqualTo(230f);
		verify(notificacionService).notifyPedidoCanceladoLocal(eq(local.getEmail()), eq(PEDIDO_ID), eq(cliente.getEmail()));
	}

	@Test
	void cancelarPedido_estadoNoEnEspera_lanzaPedidoNoCancelable() {
		Pedido pedido = pedidoEnEstado(EstadoPedido.ENVIADO, EstadoPago.APROBADO);
		when(clienteRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(Optional.of(cliente));
		when(pedidoRepository.findByIdAndClienteId(PEDIDO_ID, CLIENTE_ID)).thenReturn(Optional.of(pedido));

		assertThatThrownBy(() -> pedidoService.cancelarPedido(EMAIL_CLIENTE, PEDIDO_ID))
				.isInstanceOf(PedidoNoCancelableException.class);
		assertThat(pedido.getEstadoPedido()).isEqualTo(EstadoPedido.ENVIADO);
		verify(notificacionService, never()).notifyPedidoCanceladoLocal(any(), any(), any());
	}

	// ── getPedidoLocal ─────────────────────────────────────────────────────────

	@Test
	void getPedidoLocal_pedidoDeOtroLocal_lanzaPedidoNotFound() {
		Local localAjeno = buildLocal(LOCAL_AJENO_ID, EstadoLocal.HABILITADO, DisponibilidadLocal.DISPONIBLE, 10f);
		Pedido pedido = new Pedido(cliente, localAjeno, MetodoPago.EFECTIVO);
		ReflectionTestUtils.setField(pedido, "id", PEDIDO_ID);
		when(pedidoRepository.findByPedidoIdLocal(PEDIDO_ID)).thenReturn(pedido);

		assertThatThrownBy(() -> pedidoService.getPedidoLocal(EMAIL_LOCAL, PEDIDO_ID))
				.isInstanceOf(PedidoNotFoundException.class);
	}

	// ── usuarioPuedeVerPedido (comportamiento actual: siempre true salvo inexistencia) ──

	@Test
	void usuarioPuedeVerPedido_pedidoExistente_devuelveTrue() {
		Pedido pedido = pedidoEfectivoAprobado();
		when(pedidoRepository.findById(PEDIDO_ID)).thenReturn(Optional.of(pedido));

		assertThat(pedidoService.usuarioPuedeVerPedido(EMAIL_CLIENTE, PEDIDO_ID)).isTrue();
	}
	@Test
	void usuarioPuedeVerPedido_pedidoInexistente_retornaFalse() {
		when(pedidoRepository.findById(999L)).thenReturn(Optional.empty());

		boolean resultado = pedidoService.usuarioPuedeVerPedido(EMAIL_CLIENTE, 999L);

		assertThat(resultado).isFalse();
	}

	// ── generarComprobantePdf ──────────────────────────────────────────────────

	@Test
	void generarComprobantePdf_pedidoConItems_devuelvePdfNoVacio() throws Exception {
		Pedido pedido = pedidoEfectivoAprobado();

		byte[] pdf = pedidoService.generarComprobantePdf(pedido);

		assertThat(pdf).isNotEmpty();
		assertThat(pdf.length).isGreaterThan(100);
	}

	// ── rechazos en lote (idempotencia) ────────────────────────────────────────

	@Test
	void rejectActivePedidosByLocalId_todosYaRechazados_noLlamaSaveAll() {
		Pedido p1 = pedidoEnEstado(EstadoPedido.RECHAZADO, EstadoPago.APROBADO);
		Pedido p2 = pedidoEnEstado(EstadoPedido.RECHAZADO, EstadoPago.APROBADO);
		when(pedidoRepository.findByLocalIdAndEstadoPedidoIn(eq(LOCAL_ID), any()))
				.thenReturn(List.of(p1, p2));

		pedidoService.rejectActivePedidosByLocalId(LOCAL_ID);

		verify(pedidoRepository, never()).saveAll(any());
	}

	@Test
	void rejectActivePedidosByClienteId_algunoPendiente_saveAllUnaVez() {
		Pedido p1 = pedidoEnEstado(EstadoPedido.EN_ESPERA, EstadoPago.APROBADO);
		Pedido p2 = pedidoEnEstado(EstadoPedido.RECHAZADO, EstadoPago.APROBADO);
		when(pedidoRepository.findByClienteIdAndEstadoPedidoIn(eq(CLIENTE_ID), any()))
				.thenReturn(List.of(p1, p2));

		pedidoService.rejectActivePedidosByClienteId(CLIENTE_ID);

		assertThat(p1.getEstadoPedido()).isEqualTo(EstadoPedido.RECHAZADO);
		verify(pedidoRepository).saveAll(any());
	}

	// ── getPedidosLocalByFilter ────────────────────────────────────────────────

	@Test
	void getPedidosLocalByFilter_happyPath_devuelvePageMapeada() {
		Pedido pedido = pedidoEfectivoAprobado();
		Pageable pageable = PageRequest.of(0, 10);
		when(pedidoRepository.findByLocalWithFilters(eq(LOCAL_ID), any(), any(), any(), eq(pageable)))
				.thenReturn(new PageImpl<>(List.of(pedido)));

		Page<PedidoLocalResponse> page = pedidoService.getPedidosLocalByFilter(EMAIL_LOCAL, null, pageable);

		assertThat(page.getContent()).hasSize(1);
		assertThat(page.getContent().get(0).id()).isEqualTo(PEDIDO_ID);
	}

	@Test
	void getPedidosLocalByFilter_localBloqueado_lanzaUsuarioBloqueado() {
		local.setEstado(EstadoUsuario.BLOQUEADO);

		assertThatThrownBy(() -> pedidoService.getPedidosLocalByFilter(EMAIL_LOCAL, null, PageRequest.of(0, 10)))
				.isInstanceOf(UsuarioBloqueadoException.class);
	}

	// ── bordes de métodos ya cubiertos ─────────────────────────────────────────

	@Test
	void createPedido_cuponMayorQueBase_topaAlTotalYDejaResto() {
		cliente.setCupon(200f);
		NewPedidoDTO request = new NewPedidoDTO(
				LOCAL_ID, List.of(new NewItemPedidoDTO(PLATO_ID, 1)), MetodoPago.EFECTIVO, null, null);

		pedidoService.createPedido(EMAIL_CLIENTE, request);

		Pedido guardado = capturarPrimerPedidoGuardado();
		assertThat(guardado.getCuponAplicado()).isEqualTo(130f);
		assertThat(guardado.getTotal()).isZero();
		assertThat(cliente.getCupon()).isEqualTo(70f);
	}

	@Test
	void confirmarPago_pendiente_noCambiaEstadoNiNotifica() {
		Pedido pedido = pedidoMercadoPagoPendiente();
		when(pedidoRepository.findByIdAndClienteId(PEDIDO_ID, CLIENTE_ID)).thenReturn(Optional.of(pedido));
		when(pagoService.validarPagoMercadoPago(eq("pay123"), eq(pedido))).thenReturn(EstadoPago.PENDIENTE);

		pedidoService.confirmarPagoMercadoPago(EMAIL_CLIENTE, PEDIDO_ID, "pay123");

		assertThat(pedido.getEstadoPago()).isEqualTo(EstadoPago.PENDIENTE);
		assertThat(pedido.getEstadoPedido()).isEqualTo(EstadoPedido.EN_ESPERA);
		verify(notificacionService, never()).notifyNuevoPedido(any(), any());
	}

	@Test
	void confirmarPago_yaAprobado_esIdempotente_noConsultaMpNiRenotifica() {
		Pedido pedido = pedidoMercadoPagoPendiente();
		pedido.setEstadoPago(EstadoPago.APROBADO);
		when(pedidoRepository.findByIdAndClienteId(PEDIDO_ID, CLIENTE_ID)).thenReturn(Optional.of(pedido));

		pedidoService.confirmarPagoMercadoPago(EMAIL_CLIENTE, PEDIDO_ID, "pay123");

		verify(pagoService, never()).validarPagoMercadoPago(any(), any());
		verify(notificacionService, never()).notifyNuevoPedido(any(), any());
	}

	// ── webhook de Mercado Pago ────────────────────────────────────────────────

	@Test
	void procesarPagoWebhook_pagoAprobado_autorizaNotificaYEmiteWs() {
		Pedido pedido = pedidoMercadoPagoPendiente();
		when(pagoService.consultarPago("pay999"))
				.thenReturn(new PagoService.PagoMercadoPago(
						EstadoPago.APROBADO, String.valueOf(PEDIDO_ID), "pay999"));
		when(pedidoRepository.findById(PEDIDO_ID)).thenReturn(Optional.of(pedido));

		pedidoService.procesarPagoWebhook("pay999");

		assertThat(pedido.getEstadoPago()).isEqualTo(EstadoPago.APROBADO);
		assertThat(pedido.getMercadoPagoPaymentId()).isEqualTo("pay999");
		verify(notificacionService).notifyNuevoPedido(eq(local.getEmail()), eq(PEDIDO_ID));
		verify(messagingTemplate).convertAndSend(
				eq("/topic/pedido/" + PEDIDO_ID), any(PedidoPagoEstadoUpdate.class));
	}

	@Test
	void procesarPagoWebhook_pedidoYaAprobado_esIdempotente() {
		Pedido pedido = pedidoMercadoPagoPendiente();
		pedido.setEstadoPago(EstadoPago.APROBADO);
		when(pagoService.consultarPago("pay999"))
				.thenReturn(new PagoService.PagoMercadoPago(
						EstadoPago.APROBADO, String.valueOf(PEDIDO_ID), "pay999"));
		when(pedidoRepository.findById(PEDIDO_ID)).thenReturn(Optional.of(pedido));

		pedidoService.procesarPagoWebhook("pay999");

		verify(notificacionService, never()).notifyNuevoPedido(any(), any());
		verify(messagingTemplate, never())
				.convertAndSend(any(String.class), any(PedidoPagoEstadoUpdate.class));
	}

	@Test
	void procesarPagoWebhook_externalReferenceInvalido_noHaceNada() {
		when(pagoService.consultarPago("pay999"))
				.thenReturn(new PagoService.PagoMercadoPago(EstadoPago.APROBADO, "no-numerico", "pay999"));

		pedidoService.procesarPagoWebhook("pay999");

		verify(pedidoRepository, never()).findById(anyLong());
		verify(notificacionService, never()).notifyNuevoPedido(any(), any());
	}

	// ── Helpers ────────────────────────────────────────────────────────────────

	private Pedido capturarPrimerPedidoGuardado() {
		org.mockito.ArgumentCaptor<Pedido> captor = org.mockito.ArgumentCaptor.forClass(Pedido.class);
		verify(pedidoRepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
		return captor.getValue();
	}

	private Pedido pedidoEfectivoAprobado() {
		Pedido pedido = new Pedido(cliente, local, MetodoPago.EFECTIVO);
		pedido.agregarItem(new ItemPedido(plato, 2, 100f));
		pedido.setSubtotal(200f);
		pedido.setCostoEnvio(30f);
		pedido.setTotal(230f);
		pedido.setCuponAplicado(0f);
		pedido.setEstadoPedido(EstadoPedido.EN_ESPERA);
		pedido.setEstadoPago(EstadoPago.APROBADO);
		ReflectionTestUtils.setField(pedido, "id", PEDIDO_ID);
		return pedido;
	}

	private Pedido pedidoEnEstado(EstadoPedido estadoPedido, EstadoPago estadoPago) {
		Pedido pedido = new Pedido(cliente, local, MetodoPago.EFECTIVO);
		pedido.setSubtotal(200f);
		pedido.setCostoEnvio(30f);
		pedido.setTotal(230f);
		pedido.setEstadoPedido(estadoPedido);
		pedido.setEstadoPago(estadoPago);
		ReflectionTestUtils.setField(pedido, "id", PEDIDO_ID);
		return pedido;
	}

	private Pedido pedidoMercadoPagoPendiente() {
		Pedido pedido = new Pedido(cliente, local, MetodoPago.MERCADO_PAGO);
		pedido.setEstadoPedido(EstadoPedido.EN_ESPERA);
		pedido.setEstadoPago(EstadoPago.PENDIENTE);
		ReflectionTestUtils.setField(pedido, "id", PEDIDO_ID);
		return pedido;
	}

	private Cliente buildCliente(boolean verificado, float cupon) {
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		direccion.setLat(-34.90);
		direccion.setLon(-56.16);
		Cliente c = new Cliente(
				EMAIL_CLIENTE, "$2a$10$dummyhash", "Juan", "Pérez", 12345678L,
				direccion, LocalDate.of(1990, 1, 1), verificado);
		c.setEstado(EstadoUsuario.HABILITADO);
		c.setCupon(cupon);
		ReflectionTestUtils.setField(c, "id", CLIENTE_ID);
		return c;
	}

	private Local buildLocal(long id, EstadoLocal habilitado, DisponibilidadLocal disponible, float precioKM) {
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "Rivera", 200, 2);
		direccion.setLat(-34.91);
		direccion.setLon(-56.17);
		Local l = new Local(
				EMAIL_LOCAL, "$2a$10$dummyhash", "LocalTest", direccion,
				"Razon Social", "123456789012", "BROU", "12345678",
				Set.of(MetodoPago.EFECTIVO, MetodoPago.MERCADO_PAGO), 5, precioKM);
		l.setEstaHabilitado(habilitado);
		l.setEstaDisponible(disponible);
		l.setEstado(EstadoUsuario.HABILITADO);
		ReflectionTestUtils.setField(l, "id", id);
		return l;
	}

	private Plato buildPlato(Local local, String nombre, float precio) {
		Plato p = new Plato(local, nombre, "Descripción", precio);
		p.setEstaDisponible(true);
		ReflectionTestUtils.setField(p, "id", PLATO_ID);
		return p;
	}
}
