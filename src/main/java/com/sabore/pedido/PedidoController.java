/*
 * Controlador REST de pedidos del cliente autenticado (CU-C4 Realizar pedido): crear pedido,
 * confirmar el pago de Mercado Pago, ver el detalle de un pedido y listar el historial.
 */
package com.sabore.pedido;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/clientes/yo/pedidos")
@Tag(name = "Pedidos del cliente", description = "Realizar y consultar pedidos del cliente autenticado (CU-C4)")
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
			description = "Lista los pedidos del cliente autenticado; filtro opcional por estado del pedido.")
	public List<PedidoResponse> getPedidos(
			@ModelAttribute FilterPedidoDTO filter, Authentication authentication) {
		return pedidoService.getPedidosByFilter(authentication.getName(), filter);
	}
}
