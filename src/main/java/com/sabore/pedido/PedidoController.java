/*
 * Controlador REST de pedidos del cliente autenticado (CU-C4 Realizar pedido): crear pedido,
 * confirmar el pago de Mercado Pago, ver el detalle de un pedido y listar el historial.
 */
package com.sabore.pedido;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.PeriodoHistorialPedido;
import com.sabore.enums.Rol;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/clientes/yo/pedidos")
@Tag(name = "Cliente", description = "Endpoints bajo /clientes/** (rol CLIENTE)")
public class PedidoController {

	private final PedidoService pedidoService;

	public PedidoController(PedidoService pedidoService) {
		this.pedidoService = pedidoService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(
			summary = "Realizar pedido",
			description =
					"Crea un pedido a un local. Calcula subtotal, costo de envío, propina, cupón y total. "
							+ "Si el pago es Mercado Pago devuelve el init_point de Checkout Pro y el pago queda PENDIENTE.")
	public PedidoPagoResponse createPedido(
			@Valid @RequestBody NewPedidoDTO request, Authentication authentication) {
		return pedidoService.createPedido(authentication.getName(), request);
	}

	@GetMapping("/{id}/confirmar-pago")
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(
			summary = "Confirmar pago de Mercado Pago",
			description =
					"Confirma el pago de un pedido a partir del payment_id devuelto por Mercado Pago. "
							+ "Si el pago fue aprobado el pedido queda EN_ESPERA y se notifica al local.")
	public PedidoResponse confirmarPago(
			@PathVariable("id") Long id,
			@RequestParam("payment_id") String paymentId,
			Authentication authentication) {
		return pedidoService.confirmarPagoMercadoPago(authentication.getName(), id, paymentId);
	}

	@PatchMapping("/{id}/cancelar")
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(
			summary = "Cancelar pedido",
			description =
					"Cancela un pedido propio mientras el local aún no lo aceptó (estado EN_ESPERA). "
							+ "El valor íntegro (total + cupón aplicado) se acredita al cupón del cliente. "
							+ "Se notifica al local por correo con el email del cliente.")
	public PedidoResponse cancelarPedido(@PathVariable("id") Long id, Authentication authentication) {
		return pedidoService.cancelarPedido(authentication.getName(), id);
	}

	@GetMapping("/{id}")
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(summary = "Detalle de pedido", description = "Obtiene un pedido del cliente autenticado.")
	public PedidoResponse getPedido(@PathVariable("id") Long id, Authentication authentication) {
		return pedidoService.getPedido(authentication.getName(), id);
	}

	@GetMapping
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(
			summary = "Listar pedidos",
			description =
					"Historial paginado del cliente autenticado. Filtros opcionales: estadoPedido, "
							+ "periodo (ULTIMA_SEMANA, ULTIMOS_15_DIAS, ULTIMO_MES, ULTIMOS_3_MESES) y "
							+ "nombreLocal (subcadena case-insensitive). Orden: fecha descendente.")
	public ResponseEntity<Page<PedidoResponse>> getPedidos(
			@RequestParam(required = false) EstadoPedido estadoPedido,
			@RequestParam(required = false) PeriodoHistorialPedido periodo,
			@RequestParam(required = false, defaultValue = "") String nombreLocal,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			Authentication authentication) {
		FilterPedidoDTO filtro = new FilterPedidoDTO();
		filtro.setEstadoPedido(estadoPedido);
		filtro.setPeriodo(periodo);
		filtro.setNombreLocal(nombreLocal);

		Pageable pageable = PageRequest.of(page, size);
		return ResponseEntity.ok(
				pedidoService.getPedidosByFilter(authentication.getName(), filtro, pageable));
	}

	@PostMapping("/{id}/confirmar-entrega")
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(
			summary = "Confirmar entrega",
			description = "Cliente acusa la recepción del pedido, cambiando el estado del mismo a ENTREGADO.")
	public void ConfirmarEntrega(@AuthenticationPrincipal String emailCliente,
							  @PathVariable Long id){
		pedidoService.confirmarEntrega(id, emailCliente);
	}


}
