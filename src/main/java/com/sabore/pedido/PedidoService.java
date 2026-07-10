/*
 * Servicio de aplicación de pedidos (CU-C4 Realizar pedido).
 * Resuelve cliente/local/platos, calcula subtotal, costo de envío (distancia lineal),
 * propina, cupón y total, y deja el pedido con sus estados iniciales de pedido y de pago.
 */
package com.sabore.pedido;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.pdf.canvas.draw.SolidLine;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.LineSeparator;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.properties.VerticalAlignment;
import com.sabore.config.JacksonConfig;
import com.sabore.enums.*;
import com.sabore.exception.*;
import com.sabore.socket.FcmMensajeDTO;
import com.sabore.socket.FcmService;
import com.sabore.usuario.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoPago;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.MetodoPago;
import com.sabore.enums.PeriodoHistorialPedido;
import com.sabore.enums.Rol;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.MetodoPagoNoSoportadoException;
import com.sabore.exception.PedidoNoCancelableException;
import com.sabore.exception.PedidoNotFoundException;
import com.sabore.exception.PlatoNoDisponibleException;
import com.sabore.exception.PlatoNotFoundException;
import com.sabore.exception.PagoMercadoPagoException;
import com.sabore.exception.UsuarioNoVerificadoException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.plato.Plato;
import com.sabore.plato.PlatoRepository;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;


import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;


@Service
public class PedidoService {

	/* Tope máximo del costo de envío y mínimo de distancia facturable (misma regla que SimpleLocalDTO). */
	private static final double COSTO_ENVIO_MAXIMO = 99.0;
	private static final double DISTANCIA_MINIMA_KM = 1.0;
	private static final List<EstadoPedido> ESTADOS_RECHAZABLES =
			List.of(EstadoPedido.EN_ESPERA, EstadoPedido.ENVIADO);

	private static final List<EstadoPedido> ESTADOS_ENTREGABLES =
			List.of(EstadoPedido.ENVIADO);


	private final PedidoRepository pedidoRepository;
	private final ClienteRepository clienteRepository;
	private final LocalRepository localRepository;
	private final PlatoRepository platoRepository;
	private final RoutingAPIsService routingAPIsService;
	private final PagoService pagoService;
	private final NotificacionService notificacionService;
    private static final Logger log = LoggerFactory.getLogger(PedidoService.class);

	@Autowired
	private SimpMessagingTemplate messagingTemplate;
	private final UsuarioRepository usuarioRepository;
    private final FcmService fcmService;

	public PedidoService(
			PedidoRepository pedidoRepository,
			ClienteRepository clienteRepository,
			LocalRepository localRepository,
			PlatoRepository platoRepository,
			RoutingAPIsService routingAPIsService,
			PagoService pagoService,
			NotificacionService notificacionService,
			UsuarioRepository usuarioRepository,
			FcmService fcmService) {
		this.pedidoRepository = pedidoRepository;
		this.clienteRepository = clienteRepository;
		this.localRepository = localRepository;
		this.platoRepository = platoRepository;
		this.routingAPIsService = routingAPIsService;
		this.pagoService = pagoService;
		this.notificacionService = notificacionService;
		this.usuarioRepository = usuarioRepository;
        this.fcmService = fcmService;
	}

	/*
	 * Crea un pedido del cliente autenticado a un local: valida cliente/local/platos,
	 * calcula subtotal, costo de envío (distancia lineal), propina, cupón y total, y fija los
	 * estados iniciales. Si el método de pago es Mercado Pago el pago queda PENDIENTE y
	 * se genera la preferencia de Checkout Pro (devuelve el init_point); los demás
	 * métodos nacen APROBADO.
	 */
	@Transactional
	public PedidoPagoResponse createPedido(String emailCliente, NewPedidoDTO request) {
		Cliente cliente = getClienteVerificado(emailCliente);
		Local local = getLocalOperativo(request.localId());
		assertMetodoPagoAceptado(local, request.metodoPago());

		Pedido pedido = new Pedido(cliente, local, request.metodoPago());

		float subtotal = 0f;
		for (NewItemPedidoDTO item : request.items()) {
			Plato plato = resolvePlatoDisponible(local.getId(), item.platoId());
			float precioUnitario = plato.getPrecio();
			pedido.agregarItem(new ItemPedido(plato, item.cantidad(), precioUnitario));
			subtotal += precioUnitario * item.cantidad();
		}

		double distanciaKm = routingAPIsService.distanciaLinealKm(cliente.getDireccion(), local.getDireccion());
		float costoEnvio = calcularCostoEnvio(distanciaKm, local.getPrecioKM());
		float propina = request.propina() != null ? request.propina() : 0f;
		float baseCupon = subtotal + costoEnvio + propina;
		float cuponAplicado = aplicarCupon(cliente, baseCupon);

		pedido.setSubtotal(subtotal);
		pedido.setCostoEnvio(costoEnvio);
		pedido.setPropina(propina);
		pedido.setInstrucciones(request.instrucciones());
		pedido.setCuponAplicado(cuponAplicado);
		pedido.setTotal(baseCupon - cuponAplicado);

		aplicarEstadosIniciales(pedido);
		pedido = pedidoRepository.save(pedido);

		String initPoint = null;
		if (pedido.getMetodoPago() == MetodoPago.MERCADO_PAGO) {
			initPoint = pagoService.createPreferenciaMercadoPago(pedido, request.platform());
			pedido = pedidoRepository.save(pedido);
		}

		// Métodos distintos de Mercado Pago nacen aprobados: el local se entera de inmediato.
		if (pedido.getEstadoPago() == EstadoPago.APROBADO) {
			notificarLocalNuevoPedido(pedido);
		}

		messagingTemplate.convertAndSend(
				"/topic/local/" + local.getId(),
				new EventoNuevoPedidoDTO(TipoEventoPedido.NUEVO_PEDIDO, PedidoResponse.from(pedido))
		);

		return PedidoPagoResponse.from(pedido, initPoint);
	}

	/*
	 * Confirma el pago de un pedido de Mercado Pago a partir del payment_id (respaldo del webhook,
	 * lo llama el front al volver del redirect): consulta el estado en MP, verifica que el pago
	 * pertenezca al pedido y aplica el resultado de forma idempotente. Seguro de llamar aunque el
	 * webhook ya haya autorizado el pago: si el pedido ya está APROBADO, no reprocesa nada.
	 */
	@Transactional
	public PedidoResponse confirmarPagoMercadoPago(String emailCliente, Long idPedido, String paymentId) {
		Cliente cliente = getClienteByEmail(emailCliente);
		Pedido pedido = pedidoRepository
				.findByIdAndClienteId(idPedido, cliente.getId())
				.orElseThrow(() -> new PedidoNotFoundException("Pedido no encontrado: " + idPedido));

		if (pedido.getMetodoPago() != MetodoPago.MERCADO_PAGO) {
			throw new PagoMercadoPagoException("El pedido no se paga con Mercado Pago");
		}

		// Idempotencia: si el webhook (o una confirmación previa) ya aprobó el pago, no volvemos a
		// consultar MP ni a reprocesar; devolvemos el estado actual del pedido.
		if (pedido.getEstadoPago() == EstadoPago.APROBADO) {
			return PedidoResponse.from(pedido);
		}

		EstadoPago estadoPago = pagoService.validarPagoMercadoPago(paymentId, pedido);
		aplicarResultadoPago(pedido, paymentId, estadoPago);
		return PedidoResponse.from(pedido);
	}

	/*
	 * Procesa una notificación de pago del webhook de Mercado Pago (sin usuario autenticado):
	 * consulta el pago en MP para obtener external_reference (el id del pedido) y su estado,
	 * ubica el pedido y aplica el resultado de forma idempotente. Deja el pago autorizado sin
	 * depender de que el usuario vuelva del navegador.
	 */
	@Transactional
	public void procesarPagoWebhook(String paymentId) {
		PagoService.PagoMercadoPago pago = pagoService.consultarPago(paymentId);

		Long idPedido;
		try {
			idPedido = Long.parseLong(pago.externalReference());
		}
		catch (NumberFormatException | NullPointerException ex) {
			log.warn("Webhook de Mercado Pago con external_reference inválido: {}", pago.externalReference());
			return;
		}

		Pedido pedido = pedidoRepository.findById(idPedido).orElse(null);
		if (pedido == null) {
			log.warn("Webhook de Mercado Pago para pedido inexistente: {}", idPedido);
			return;
		}
		if (pedido.getMetodoPago() != MetodoPago.MERCADO_PAGO) {
			log.warn("Webhook de Mercado Pago para pedido {} que no se paga con MP", idPedido);
			return;
		}
		// Idempotencia: MP reintenta y envía duplicados; si ya está aprobado, no reprocesamos.
		if (pedido.getEstadoPago() == EstadoPago.APROBADO) {
			return;
		}

		aplicarResultadoPago(pedido, paymentId, pago.estado());
	}

	/*
	 * Aplica el estado de pago resuelto en MP a un pedido cuyo pago aún no estaba APROBADO.
	 * Guarda el payment_id y el estado; si quedó APROBADO, notifica al local (solo si el pedido
	 * sigue EN_ESPERA, su estado inicial) y emite el evento de estado de pago por WebSocket a
	 * /topic/pedido/{id}. Compartido por la confirmación manual y el webhook.
	 */
	private void aplicarResultadoPago(Pedido pedido, String paymentId, EstadoPago estadoPago) {
		pedido.setMercadoPagoPaymentId(paymentId);
		pedido.setEstadoPago(estadoPago);
		pedido = pedidoRepository.save(pedido);

		if (estadoPago == EstadoPago.APROBADO) {
			if (pedido.getEstadoPedido() == EstadoPedido.EN_ESPERA) {
				notificarLocalNuevoPedido(pedido);
			}
			messagingTemplate.convertAndSend(
					"/topic/pedido/" + pedido.getId(), PedidoPagoEstadoUpdate.from(pedido));
		}
	}

	/* Devuelve el detalle de un pedido del cliente autenticado (404 si no existe o no es suyo). */
	@Transactional(readOnly = true)
	public PedidoResponse getPedido(String emailCliente, Long idPedido) {
		Cliente cliente = getClienteByEmail(emailCliente);
		Pedido pedido = pedidoRepository
				.findByIdAndClienteId(idPedido, cliente.getId())
				.orElseThrow(() -> new PedidoNotFoundException("Pedido no encontrado: " + idPedido));
		return PedidoResponse.from(pedido);
	}

	/**
	 * Lista pedidos del cliente autenticado con filtros opcionales (estado, periodo, nombre del local)
	 * y paginación. Orden en repositorio: fecha descendente.
	 */
	@Transactional(readOnly = true)
	public Page<PedidoResponse> getPedidosByFilter(
			String emailCliente, FilterPedidoDTO filtro, Pageable pageable) {
		Cliente cliente = getClienteByEmail(emailCliente);
		FilterPedidoDTO criteria = filtro != null ? filtro : new FilterPedidoDTO();
		Instant fechaDesde = resolveFechaDesde(criteria.getPeriodo());
		return pedidoRepository
				.findByClienteWithFilters(
						cliente.getId(),
						criteria.getEstadoPedido(),
						fechaDesde,
						criteria.getNombreLocal(),
						pageable)
				.map(PedidoResponse::from);
	}

	/**
	 * Convierte un periodo relativo en la fecha mínima inclusive del filtro.
	 * {@code null} indica que no se acota por fecha.
	 */
	private Instant resolveFechaDesde(PeriodoHistorialPedido periodo) {
		if (periodo == null) {
			return null;
		}
		return Instant.now().minus(Duration.ofDays(periodo.getDias()));
	}

	/**
	 * Lista pedidos del local autenticado con filtros opcionales (estado, periodo, nombre del local)
	 * y paginación. Orden en repositorio: fecha descendente.
	 */
	@Transactional(readOnly = true)
	public Page<PedidoLocalResponse> getPedidosLocalByFilter(String emailLocal, FilterPedidoDTO filtro, Pageable pageable) {

		Local local = localRepository.findByEmail(emailLocal).orElseThrow(() -> new LocalNotFoundException("Local no encontrado"));

		validarLocal(local);

		FilterPedidoDTO criteria = filtro != null ? filtro : new FilterPedidoDTO();
		Instant fechaDesde = resolveFechaDesde(criteria.getPeriodo());

		return pedidoRepository
				.findByLocalWithFilters(
						local.getId(),
						criteria.getEstadoPedido(),
						fechaDesde,
						criteria.getNombreLocal(),
						pageable)
				.map(PedidoLocalResponse::from);
	}

	/**
	**	Devuelve detalle de un pedido a Local autenticado
	 * */
	@Transactional(readOnly = true)
	public PedidoLocalResponse getPedidoLocal(String email, Long idPedido){
		Pedido pedido = pedidoRepository.findByPedidoIdLocal(idPedido);
		Local local = localRepository.findByEmail(email).orElseThrow(() -> new LocalNotFoundException("Local no encontrado.")) ;

		validarLocal(local);

		if(!pedido.getLocal().getId().equals(local.getId()))
			throw new PedidoNotFoundException("Pedido no pertenece al local.");

		return PedidoLocalResponse.from(pedido);
	}

	/**
	 * Local autenticado acepta pedidos que tienen estado EN_ESPERA y pago APROBADO.
	 * Notifica al cliente por mail con comprobante adjunto.
	 * Pedidos pasan a estado ENVIADO.
	 */
	@Transactional
	public void acceptPedido(String localEmail, Long idPedido, Long tiempoEstimado) throws Exception{
		Local local = localRepository.findByEmail(localEmail).orElseThrow(() -> new LocalNotFoundException("Local no encontrado"));
		Pedido pedido = pedidoRepository.findByIdAndLocalId(idPedido, local.getId())
						.orElseThrow(() -> new PedidoNotFoundException("Pedido no encontradao"));

		validarPedido(pedido);
		validarLocal(local);

		pedido.setEstadoPedido(EstadoPedido.ENVIADO);
		pedido.setFechaEntregaEstimada(Instant.now().plus(Duration.ofMinutes(tiempoEstimado)));

		byte[] comprobante = generarComprobantePdf(pedido);

        try {
            notificacionService.enviarComprobanteCompra(pedido.getCliente().getEmail(), comprobante, idPedido, tiempoEstimado);
        } catch (Exception e) {
            log.error("No se pudo enviar el comprobante de compra para el pedido {}", pedido.getId(), e);
        }
		messagingTemplate.convertAndSend("/topic/pedido/" + idPedido, new PedidoEstadoUpdate(pedido.getEstadoPedido(),
																		pedido.getFechaEntregaEstimada()));
		fcmService.enviarNotificacionPedido(new FcmMensajeDTO(pedido.getCliente().getFcmToken(), "Pedido enviado", "Tu pedido ya está en camino!",
				Map.of("pedidoId", pedido.getId().toString(), "estadoPedido", pedido.getEstadoPedido().name())));

	}

	/**
	 * Local autenticado rechaza pedidos que tienen estado EN_ESPERA y pago APROBADO.
	 * Notifica al cliente por mail informando el reembolso mediante dinero de la aplicación.
	 * Pedidos pasan a estado RECHAZADO.
	 */
    @Transactional
	public void rejectPedido(String localEmail, Long idPedido){
		Local local = localRepository.findByEmail(localEmail).orElseThrow(() -> new LocalNotFoundException("Local no encontrado"));
		Pedido pedido = pedidoRepository.findByIdAndLocalId(idPedido, local.getId())
				.orElseThrow(() -> new PedidoNotFoundException("Pedido no encontradao"));
		Cliente cliente = pedido.getCliente();

		if(cliente.getEstado() != EstadoUsuario.HABILITADO)
			throw new UsuarioBloqueadoException("Usuario bloqueado");

		validarPedido(pedido);
		validarLocal(local);

		pedido.setEstadoPedido(EstadoPedido.RECHAZADO);

		float montoReembolsado = pedido.getTotal() + pedido.getCuponAplicado();

		cliente.setCupon(cliente.getCupon() + montoReembolsado);

		try {
			notificacionService.notifyClientePedidosCanceladosPorLocal(cliente.getEmail(), montoReembolsado);
		} catch (Exception e) {
			log.error("No se pudo notificar al cliente el rechazo del pedido {}", pedido.getId(), e);
		}

		fcmService.enviarNotificacionPedido(new FcmMensajeDTO(pedido.getCliente().getFcmToken(), "Pedido rechazado", "El local rechazó tu pedido. Te dimos un bono de compensación.",
				Map.of("pedidoId", pedido.getId().toString(), "estadoPedido", pedido.getEstadoPedido().name())));

		PedidoEstadoUpdate update = new PedidoEstadoUpdate(pedido.getEstadoPedido(), pedido.getFechaEntregaEstimada());
		messagingTemplate.convertAndSend("/topic/pedido/" + pedido.getId(), update);
	}

	@Transactional
	public void confirmarEntrega(Long idPedido, String emailCliente){
		Cliente cliente = clienteRepository.findByEmail(emailCliente).orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado"));
		Pedido pedido = pedidoRepository.findById(idPedido).orElseThrow(() -> new PedidoNotFoundException("Pedido no encontrado"));

		validarLocal(pedido.getLocal());

		if(cliente.getEstado() != EstadoUsuario.HABILITADO)
			throw new UsuarioBloqueadoException("Usuario bloqueado");

		if(!ESTADOS_ENTREGABLES.contains(pedido.getEstadoPedido()))
			throw new PedidoEstadoInvalidoException("El estado del pedido no es apto para confirmar la entrega");
		if(pedido.getEstadoPago() != EstadoPago.APROBADO)
			throw new PagoNoAprobadoException("El pago del pedido aun no fue aprobado.");

		pedido.setEstadoPedido(EstadoPedido.ENTREGADO);

		messagingTemplate.convertAndSend(
				"/topic/local/" + pedido.getLocal().getId(),
				new EventoCambioPedidoDTO(TipoEventoPedido.CAMBIO_PEDIDO, Instant.now(), pedido.getId(), pedido.getEstadoPedido()));
	}

	/*
	 * Cancela un pedido del cliente autenticado: solo si está EN_ESPERA (el local aún no lo aceptó).
	 * Acredita el valor íntegro del pedido (total + cuponAplicado) al cupón del cliente
	 * y notifica al local con el email del cliente para que pueda contactarlo.
	 */
	@Transactional
	public PedidoResponse cancelarPedido(String emailCliente, Long idPedido) {
		Cliente cliente = getClienteByEmail(emailCliente);
		Pedido pedido = pedidoRepository
				.findByIdAndClienteId(idPedido, cliente.getId())
				.orElseThrow(() -> new PedidoNotFoundException("Pedido no encontrado: " + idPedido));

		if (pedido.getEstadoPedido() != EstadoPedido.EN_ESPERA) {
			throw new PedidoNoCancelableException(
					"El pedido solo puede cancelarse si está en estado EN_ESPERA");
		}

		pedido.setEstadoPedido(EstadoPedido.CANCELADO);
		cliente.setCupon(cliente.getCupon() + pedido.getTotal() + pedido.getCuponAplicado());

		pedido = pedidoRepository.save(pedido);

		try {
			notificacionService.notifyPedidoCanceladoLocal(
					pedido.getLocal().getEmail(), pedido.getId(), cliente.getEmail());
		} catch (Exception e) {
			log.error("No se pudo notificar al local la cancelación del pedido {}", pedido.getId(), e);
		}

		messagingTemplate.convertAndSend(
				"/topic/local/" + pedido.getLocal().getId(),
				new EventoCambioPedidoDTO(TipoEventoPedido.CAMBIO_PEDIDO, Instant.now(), pedido.getId(), pedido.getEstadoPedido()));

		return PedidoResponse.from(pedido);
	}

	/* comprueba estados de pedido */
	public void validarPedido(Pedido pedido){
		if(pedido.getEstadoPedido() != EstadoPedido.EN_ESPERA)
			throw new PedidoEstadoInvalidoException("El estado del pedido debe ser 'EN_ESPERA'");

		if(pedido.getEstadoPago() != EstadoPago.APROBADO)
			throw new PagoNoAprobadoException("El pago del pedido aun no fue aprobado.");
	}

	public void validarLocal(Local local){
		if(local.getEstado() != EstadoUsuario.HABILITADO)
			throw new UsuarioBloqueadoException("El usuario está bloqueado.");
		if(local.getEstaHabilitado() != EstadoLocal.HABILITADO)
			throw new LocalNoHabilitadoException("El local no está habilitado.");
		if(local.getEstaDisponible() != DisponibilidadLocal.DISPONIBLE)
			throw new LocalNoHabilitadoException("Local debe estar abierto.");
	}

	@Transactional
	public void rejectActivePedidosByClienteId(Long clienteId) {
		rejectActivePedidos(pedidoRepository.findByClienteIdAndEstadoPedidoIn(clienteId, ESTADOS_RECHAZABLES));
	}

	/* Rechaza pedidos activos del local (EN_ESPERA). Idempotente. */
	@Transactional
	public void rejectActivePedidosByLocalId(Long localId) {
		rejectActivePedidos(pedidoRepository.findByLocalIdAndEstadoPedidoIn(localId, ESTADOS_RECHAZABLES));
	}

	/* Devuelve los pedidos activos (EN_ESPERA) del cliente. */
	@Transactional(readOnly = true)
	public List<Pedido> getActivePedidosByClienteId(Long clienteId) {
		return pedidoRepository.findByClienteIdAndEstadoPedidoIn(clienteId, ESTADOS_RECHAZABLES);
	}

	/* Devuelve los pedidos activos (EN_ESPERA) del local. */
	@Transactional(readOnly = true)
	public List<Pedido> getActivePedidosByLocalId(Long localId) {
		return pedidoRepository.findByLocalIdAndEstadoPedidoIn(localId, ESTADOS_RECHAZABLES);
	}

	private void rejectActivePedidos(List<Pedido> pedidos) {
		boolean changed = false;
		for (Pedido pedido : pedidos) {
			if (pedido.getEstadoPedido() != EstadoPedido.RECHAZADO) {
				pedido.setEstadoPedido(EstadoPedido.RECHAZADO);
				changed = true;
			}
		}
		if (changed) {
			pedidoRepository.saveAll(pedidos);
		}
	}

	/* Resuelve el cliente autenticado por email (sin exigir verificación; para consultas). */
	private Cliente getClienteByEmail(String emailCliente) {
		String email = emailCliente.trim().toLowerCase();
		return clienteRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado: " + email));
	}

	/* Resuelve el cliente autenticado y exige que su cuenta esté verificada (para realizar pedidos). */
	private Cliente getClienteVerificado(String emailCliente) {
		Cliente cliente = getClienteByEmail(emailCliente);
		if (!cliente.isVerificado()) {
			throw new UsuarioNoVerificadoException("El cliente debe verificar su cuenta para realizar pedidos");
		}
		return cliente;
	}

	/* Resuelve el local destino y exige que esté habilitado y disponible para recibir pedidos. */
	private Local getLocalOperativo(Long localId) {
		Local local = localRepository
				.findById(localId)
				.orElseThrow(() -> new UsuarioNotFoundException("Local no encontrado: " + localId));
		if (local.getRol() != Rol.LOCAL) {
			throw new AccessDeniedException("El destino del pedido no es un local");
		}
		if (local.getEstaHabilitado() != EstadoLocal.HABILITADO) {
			throw new LocalNoHabilitadoException("El local no está habilitado para recibir pedidos");
		}
		if (local.getEstaDisponible() != DisponibilidadLocal.DISPONIBLE) {
			throw new LocalNoHabilitadoException("El local no está disponible para recibir pedidos");
		}
		return local;
	}

	/* Verifica que el método de pago elegido esté entre los aceptados por el local. */
	private void assertMetodoPagoAceptado(Local local, MetodoPago metodoPago) {
		if (!local.getMetodosDePago().contains(metodoPago)) {
			throw new MetodoPagoNoSoportadoException(
					"El local no acepta el método de pago seleccionado: " + metodoPago);
		}
	}

	/* Resuelve un plato del menú del local y exige que esté disponible. */
	private Plato resolvePlatoDisponible(Long localId, Long platoId) {
		Plato plato = platoRepository
				.findByIdAndLocalId(platoId, localId)
				.orElseThrow(() -> new PlatoNotFoundException(
						"Plato no encontrado en el menú del local: " + platoId));
		if (!plato.isEstaDisponible()) {
			throw new PlatoNoDisponibleException("El plato no está disponible: " + plato.getNombre());
		}
		return plato;
	}

	/*
	 * Costo de envío a partir de la distancia lineal: mínimo 1 km facturable y tope de 99
	 * (misma fórmula que SimpleLocalDTO: min(max(distanciaKm, 1) * precioKM, 99)).
	 */
	private float calcularCostoEnvio(double distanciaKm, float precioKM) {
		double costo = Math.min(Math.max(distanciaKm, DISTANCIA_MINIMA_KM) * precioKM, COSTO_ENVIO_MAXIMO);
		return (float) costo;
	}

	/*
	 * Aplica el cupón del cliente sin superar el monto a pagar y descuenta el saldo usado.
	 * Devuelve el monto efectivamente aplicado.
	 */
	private float aplicarCupon(Cliente cliente, float montoAPagar) {
		float saldoCupon = cliente.getCupon();
		if (saldoCupon <= 0f || montoAPagar <= 0f) {
			return 0f;
		}
		float aplicado = Math.min(saldoCupon, montoAPagar);
		cliente.setCupon(saldoCupon - aplicado);
		return aplicado;
	}

	/*
	 * Estados iniciales: Mercado Pago deja el pago PENDIENTE (la preferencia se genera aparte);
	 * los demás métodos quedan APROBADO. En ambos casos el ciclo de vida arranca en EN_ESPERA.
	 */
	private void aplicarEstadosIniciales(Pedido pedido) {
		pedido.setEstadoPedido(EstadoPedido.EN_ESPERA);
		if (pedido.getMetodoPago() == MetodoPago.MERCADO_PAGO) {
			pedido.setEstadoPago(EstadoPago.PENDIENTE);
		}
		else {
			pedido.setEstadoPago(EstadoPago.APROBADO);
		}
	}


	// logica de socket que verifica que el usuario sea apto para establecer conexion con local
	public boolean usuarioPuedeVerLocal(String email, Long idLocal){
		Local localConsultado = localRepository.findById(idLocal).orElseThrow(() -> new LocalNotFoundException("Local invalido"));
		Boolean autorizado = true;

		Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow(() -> new UsuarioNotFoundException("usuario not found"));

		try{
			validarLocal(localConsultado);
		} catch (Exception e) {
			autorizado = false;}

		if(usuario instanceof Cliente){
			return false;

		}else if(usuario instanceof Local local){

			try{
				validarLocal(local);
			} catch (Exception e) {
				autorizado = false;}

			// local no puede conectarse a otro local
			if(!local.getId().equals(idLocal))
				autorizado = false;
		}

		return autorizado;
	}


	@Transactional(readOnly = true)
	public boolean usuarioPuedeVerPedido(String email, Long idPedido){
		Pedido pedido = pedidoRepository.findById(idPedido).orElse(null);
		if (pedido == null) return false;

		Cliente cliente = clienteRepository.findByEmail(email).orElse(null);
		if (cliente == null) return false;

		if (cliente.getEstado() != EstadoUsuario.HABILITADO) return false;

		Long idClienteDelPedido = pedido.getCliente().getId();
		Long idClienteLogueado = cliente.getId();

		if (!idClienteDelPedido.equals(idClienteLogueado)) return false;

		try {
			validarLocal(pedido.getLocal());
			validarPedido(pedido);
		} catch (Exception e) {
			return false;
		}

		return true;
	}

	/* Avisa al local del pedido (pago confirmado) reutilizando NotificacionService. */
	private void notificarLocalNuevoPedido(Pedido pedido) {
		notificacionService.notifyNuevoPedido(pedido.getLocal().getEmail(), pedido.getId());
	}

	public byte[] generarComprobantePdf(Pedido pedido) throws Exception {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();

		PdfWriter writer = new PdfWriter(baos);
		PdfDocument pdfDoc = new PdfDocument(writer);
		Document document = new Document(pdfDoc);
		document.setMargins(40, 40, 40, 40);

		// --- Extracción de variables repetidas ---
		Local local = pedido.getLocal();
		Direccion direccionLocal = local.getDireccion();
		Cliente cliente = pedido.getCliente();
		Direccion direccionCliente = cliente.getDireccion();

		// --- NUEVA ESTRUCTURA: Encabezado Principal (Branding vs Tipo de Documento) ---
		Table topHeader = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
				.setWidth(UnitValue.createPercentValue(100))
				.setMarginBottom(20);

		// Izquierda: Nombre de la Plataforma
		Cell cellPlataforma = new Cell().setBorder(Border.NO_BORDER).setTextAlignment(TextAlignment.LEFT);
		cellPlataforma.add(new Paragraph("Sabore")
				.setBold()
				.setFontSize(22)
				.setFontColor(ColorConstants.DARK_GRAY));
		cellPlataforma.add(new Paragraph("Comprobante de Compra Online")
				.setFontSize(11)
				.setFontColor(ColorConstants.GRAY));

		// Derecha: Número de Comprobante Destacado
		Cell cellTituloDoc = new Cell().setBorder(Border.NO_BORDER).setTextAlignment(TextAlignment.RIGHT);
		cellTituloDoc.add(new Paragraph("COMPROBANTE")
				.setBold()
				.setFontSize(11)
				.setFontColor(ColorConstants.GRAY));
		cellTituloDoc.add(new Paragraph("N° " + pedido.getId())
				.setBold()
				.setFontSize(18)
				.setFontColor(ColorConstants.DARK_GRAY));

		DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(JacksonConfig.ZONA_APP);
		String fechaFormateada = (pedido.getFecha() != null)
				? formato.format(pedido.getFecha())
				: formato.format(Instant.now());

		cellTituloDoc.add(new Paragraph(fechaFormateada).setFontSize(11).setFontColor(ColorConstants.DARK_GRAY).setMarginBottom(10));


		topHeader.addCell(cellPlataforma);
		topHeader.addCell(cellTituloDoc);
		document.add(topHeader);

		// Línea divisoria superior completa
		document.add(new LineSeparator(new SolidLine(1f)).setFontColor(ColorConstants.DARK_GRAY).setMarginBottom(20));

		// --- Header de 2 Columnas (Detalles del Local vs. Detalles del Cliente) ---
		Table datosHeader = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
				.setWidth(UnitValue.createPercentValue(100));

		// Columna Izquierda: Datos del Comercio (Vendedor)
		Cell celdaIzq = new Cell()
				.setBorder(Border.NO_BORDER)
				.setVerticalAlignment(VerticalAlignment.TOP)
				.setTextAlignment(TextAlignment.LEFT);

		celdaIzq.add(new Paragraph("COMERCIO").setBold().setFontSize(10).setFontColor(ColorConstants.GRAY).setMarginBottom(2));
		celdaIzq.add(new Paragraph(local.getNombre()).setBold().setFontSize(12).setFontColor(ColorConstants.DARK_GRAY));
		celdaIzq.add(new Paragraph(local.getRazonSocial()).setFontSize(11).setFontColor(ColorConstants.GRAY));
		celdaIzq.add(new Paragraph(direccionLocal.getCalle() + " " +
				direccionLocal.getApto() + ", " +
				direccionLocal.getDepartamento()).setFontSize(11).setFontColor(ColorConstants.DARK_GRAY));
		celdaIzq.add(new Paragraph("RUT: " + local.getRut()).setFontSize(11).setFontColor(ColorConstants.DARK_GRAY));

		// Columna Derecha: Datos de la Fecha y el Cliente (Comprador)
		Cell celdaDer = new Cell()
				.setBorder(Border.NO_BORDER)
				.setVerticalAlignment(VerticalAlignment.TOP)
				.setTextAlignment(TextAlignment.RIGHT);

//		celdaDer.add(new Paragraph("FECHA Y HORA").setBold().setFontSize(10).setFontColor(ColorConstants.GRAY).setMarginBottom(2));

		celdaDer.add(new Paragraph("CLIENTE").setBold().setFontSize(10).setFontColor(ColorConstants.GRAY).setMarginBottom(2));
		celdaDer.add(new Paragraph(cliente.getNombre() + " " + cliente.getApellido()).setBold().setFontSize(12).setFontColor(ColorConstants.DARK_GRAY));
		celdaDer.add(new Paragraph("CI: " + cliente.getCi() + "  |  " + cliente.getEmail()).setFontSize(11).setFontColor(ColorConstants.DARK_GRAY));
		celdaDer.add(new Paragraph(direccionCliente.getCalle() + " " + direccionCliente.getApto()).setFontSize(11).setFontColor(ColorConstants.DARK_GRAY));
		celdaDer.add(new Paragraph("Método de Pago: " + pedido.getMetodoPago()).setFontSize(11).setItalic().setFontColor(ColorConstants.DARK_GRAY).setMarginTop(4));

		datosHeader.addCell(celdaIzq);
		datosHeader.addCell(celdaDer);
		document.add(datosHeader);

		// --- Tabla de Ítems (Fuentes Agrandadas) ---
		Table table = new Table(UnitValue.createPercentArray(new float[]{4, 1, 2}))
				.setWidth(UnitValue.createPercentValue(100))
				.setHorizontalAlignment(HorizontalAlignment.CENTER)
				.setMarginTop(40);

		table.addHeaderCell(celdaHeader("Producto", TextAlignment.LEFT));
		table.addHeaderCell(celdaHeader("Cant.", TextAlignment.CENTER));
		table.addHeaderCell(celdaHeader("Subtotal", TextAlignment.RIGHT));

		for (ItemPedido item : pedido.getItems()) {
			int cantidad = item.getCantidad();
			BigDecimal precioUnitario = BigDecimal.valueOf(item.getPrecioUnitario());
			BigDecimal subtotalItem = precioUnitario.multiply(BigDecimal.valueOf(cantidad));

			table.addCell(celdaItem(item.getPlato().getNombre(), TextAlignment.LEFT));
			table.addCell(celdaItem(String.valueOf(cantidad), TextAlignment.CENTER));
			table.addCell(celdaItem("$ " + subtotalItem.setScale(2, RoundingMode.HALF_UP), TextAlignment.RIGHT));
		}

		document.add(table);

		// --- Bloque de Totales (Fuentes Agrandadas) ---
		Table totalTable = new Table(UnitValue.createPercentArray(new float[]{5, 2}))
				.setWidth(UnitValue.createPercentValue(100))
				.setHorizontalAlignment(HorizontalAlignment.CENTER)
				.setMarginTop(15);

		totalTable.addCell(new Cell(1, 2)
				.setBorder(Border.NO_BORDER)
				.setBorderTop(new SolidBorder(ColorConstants.GRAY, 0.5f))
				.setPaddingTop(5));

		totalTable.addCell(celdaLabel("Subtotal:"));
		totalTable.addCell(celdaValor(pedido.getSubtotal()));

		if (pedido.getCuponAplicado() > 0) {
			totalTable.addCell(celdaLabel("Descuento (cupón):"));
			totalTable.addCell(celdaValor(pedido.getCuponAplicado() * -1));
		}

		totalTable.addCell(celdaLabel("Costo envío:"));
		totalTable.addCell(celdaValor(pedido.getCostoEnvio()));

		totalTable.addCell(celdaLabel("Propina:"));
		totalTable.addCell(celdaValor(pedido.getPropina()));


		totalTable.addCell(new Cell(1, 2)
				.setBorder(Border.NO_BORDER)
				.setBorderTop(new SolidBorder(ColorConstants.GRAY, 0.5f))
				.setPaddingTop(5));

		totalTable.addCell(new Cell()
				.add(new Paragraph("Total:").setBold().setFontSize(14).setFontColor(ColorConstants.DARK_GRAY))
				.setBorder(Border.NO_BORDER)
				.setTextAlignment(TextAlignment.RIGHT));

		totalTable.addCell(new Cell()
				.add(new Paragraph("$ " + String.format("%.2f", pedido.getTotal())).setBold().setFontSize(14).setFontColor(ColorConstants.DARK_GRAY))
				.setBorder(Border.NO_BORDER)
				.setTextAlignment(TextAlignment.RIGHT));

		document.add(totalTable);

		document.close();
		return baos.toByteArray();
	}

// --- Métodos Helper con Fuentes Actualizadas (Base 11pt) ---

	private Cell celdaLabel(String texto) {
		return new Cell()
				.add(new Paragraph(texto).setFontSize(11).setFontColor(ColorConstants.DARK_GRAY))
				.setBorder(Border.NO_BORDER)
				.setTextAlignment(TextAlignment.RIGHT)
				.setPaddingBottom(3);
	}

	private Cell celdaValor(Float valor) {
		String valorFormateado = (valor != null) ? String.format("%.2f", valor) : "0.00";
		return new Cell()
				.add(new Paragraph("$ " + valorFormateado).setFontSize(11).setFontColor(ColorConstants.DARK_GRAY))
				.setBorder(Border.NO_BORDER)
				.setTextAlignment(TextAlignment.RIGHT)
				.setPaddingBottom(3);
	}

	private Cell celdaHeader(String texto, TextAlignment align) {
		return new Cell()
				.add(new Paragraph(texto).setFontSize(12).setBold().setFontColor(ColorConstants.DARK_GRAY))
				.setBorder(Border.NO_BORDER)
				.setBorderBottom(new SolidBorder(ColorConstants.DARK_GRAY, 1.5f))
				.setTextAlignment(align)
				.setPaddingBottom(6);
	}

	private Cell celdaItem(String texto, TextAlignment align) {
		return new Cell()
				.add(new Paragraph(texto).setFontSize(11).setFontColor(ColorConstants.DARK_GRAY))
				.setBorder(Border.NO_BORDER)
				.setTextAlignment(align)
				.setPaddingTop(6)
				.setPaddingBottom(6);
	}


}
