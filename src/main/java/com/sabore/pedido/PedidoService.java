/*
 * Servicio de aplicación de pedidos (CU-C4 Realizar pedido).
 * Resuelve cliente/local/platos, calcula subtotal, costo de envío (distancia lineal),
 * propina, cupón y total, y deja el pedido con sus estados iniciales de pedido y de pago.
 */
package com.sabore.pedido;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
import com.sabore.usuario.NotificacionService;
import com.sabore.usuario.RoutingAPIsService;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@Service
public class PedidoService {

	/* Tope máximo del costo de envío y mínimo de distancia facturable (misma regla que SimpleLocalDTO). */
	private static final double COSTO_ENVIO_MAXIMO = 99.0;
	private static final double DISTANCIA_MINIMA_KM = 1.0;
	private static final List<EstadoPedido> ESTADOS_RECHAZABLES =
			List.of(EstadoPedido.EN_ESPERA, EstadoPedido.EN_PREPARACION);

	private final PedidoRepository pedidoRepository;
	private final ClienteRepository clienteRepository;
	private final LocalRepository localRepository;
	private final PlatoRepository platoRepository;
	private final RoutingAPIsService routingAPIsService;
	private final PagoService pagoService;
	private final NotificacionService notificacionService;

	public PedidoService(
			PedidoRepository pedidoRepository,
			ClienteRepository clienteRepository,
			LocalRepository localRepository,
			PlatoRepository platoRepository,
			RoutingAPIsService routingAPIsService,
			PagoService pagoService,
			NotificacionService notificacionService) {
		this.pedidoRepository = pedidoRepository;
		this.clienteRepository = clienteRepository;
		this.localRepository = localRepository;
		this.platoRepository = platoRepository;
		this.routingAPIsService = routingAPIsService;
		this.pagoService = pagoService;
		this.notificacionService = notificacionService;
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
			initPoint = pagoService.createPreferenciaMercadoPago(pedido);
			pedido = pedidoRepository.save(pedido);
		}

		// Métodos distintos de Mercado Pago nacen aprobados: el local se entera de inmediato.
		if (pedido.getEstadoPago() == EstadoPago.APROBADO) {
			notificarLocalNuevoPedido(pedido);
		}

		return PedidoPagoResponse.from(pedido, initPoint);
	}

	/*
	 * Confirma el pago de un pedido de Mercado Pago a partir del payment_id: consulta el estado
	 * en MP, lo guarda y, si quedó APROBADO, deja el pedido EN_ESPERA y notifica al local.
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

		EstadoPago estadoPago = pagoService.validarPagoMercadoPago(paymentId, pedido);
		pedido.setMercadoPagoPaymentId(paymentId);
		pedido.setEstadoPago(estadoPago);

		boolean reciénAprobado = estadoPago == EstadoPago.APROBADO;
		if (reciénAprobado) {
			pedido.setEstadoPedido(EstadoPedido.EN_ESPERA);
		}

		pedido = pedidoRepository.save(pedido);

		if (reciénAprobado) {
			notificarLocalNuevoPedido(pedido);
		}

		return PedidoResponse.from(pedido);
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
		LocalDateTime fechaDesde = resolveFechaDesde(criteria.getPeriodo());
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
	private LocalDateTime resolveFechaDesde(PeriodoHistorialPedido periodo) {
		if (periodo == null) {
			return null;
		}
		return LocalDateTime.now().minusDays(periodo.getDias());
	}

	/* Rechaza pedidos activos del cliente (EN_ESPERA o EN_PREPARACION). Idempotente. */
	@Transactional
	public void rejectActivePedidosByClienteId(Long clienteId) {
		rejectActivePedidos(pedidoRepository.findByClienteIdAndEstadoPedidoIn(clienteId, ESTADOS_RECHAZABLES));
	}

	/* Rechaza pedidos activos del local (EN_ESPERA o EN_PREPARACION). Idempotente. */
	@Transactional
	public void rejectActivePedidosByLocalId(Long localId) {
		rejectActivePedidos(pedidoRepository.findByLocalIdAndEstadoPedidoIn(localId, ESTADOS_RECHAZABLES));
	}

	/* Devuelve los pedidos activos (EN_ESPERA o EN_PREPARACION) del cliente. */
	@Transactional(readOnly = true)
	public List<Pedido> getActivePedidosByClienteId(Long clienteId) {
		return pedidoRepository.findByClienteIdAndEstadoPedidoIn(clienteId, ESTADOS_RECHAZABLES);
	}

	/* Devuelve los pedidos activos (EN_ESPERA o EN_PREPARACION) del local. */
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

	/* Avisa al local del pedido (pago confirmado) reutilizando NotificacionService. */
	private void notificarLocalNuevoPedido(Pedido pedido) {
		notificacionService.notifyNuevoPedido(pedido.getLocal().getEmail(), pedido.getId());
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
		notificacionService.notifyPedidoCanceladoLocal(
				pedido.getLocal().getEmail(), pedido.getId(), cliente.getEmail());

		return PedidoResponse.from(pedido);
	}
}
