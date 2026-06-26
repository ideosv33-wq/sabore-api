/*
 * Controlador REST de reclamos del cliente autenticado: alta, listado paginado y detalle.
 */
package com.sabore.postventa;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.EstadoReclamo;
import com.sabore.enums.Rol;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/clientes/yo/reclamos")
@Tag(name = "Postventa", description = "Favoritos, reclamos y métricas del cliente y del local")
public class ClienteReclamoController {

	private final ReclamoService reclamoService;

	public ClienteReclamoController(ReclamoService reclamoService) {
		this.reclamoService = reclamoService;
	}

	@PostMapping
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(
			summary = "Registrar reclamo",
			description =
					"Crea un reclamo sobre un pedido propio en estado EN_ESPERA, ENVIADO o ENTREGADO "
							+ "(no RECHAZADO ni CANCELADO). Un solo reclamo por pedido y cliente. Estado inicial EN_ESPERA.")
	public ReclamoSimpleResponse createReclamo(
			Authentication authentication, @RequestBody @Valid NewReclamoDTO newReclamoDTO) {
		return reclamoService.createReclamo(authentication.getName(), newReclamoDTO);
	}

	@GetMapping
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(
			summary = "Listar reclamos del cliente",
			description = "Historial paginado de reclamos del cliente autenticado. Filtro opcional por estado.")
	public Page<ReclamoSimpleResponse> getReclamos(
			Authentication authentication,
			@RequestParam(required = false) EstadoReclamo estado,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		Pageable pageable = PageRequest.of(page, size);
		return reclamoService.getReclamosCliente(authentication.getName(), estado, pageable);
	}

	@GetMapping("/{id}")
	@AutorizadoPara(Rol.CLIENTE)
	@Operation(summary = "Detalle de reclamo", description = "Obtiene un reclamo del cliente autenticado con datos del pedido.")
	public ReclamoResponse getReclamo(Authentication authentication, @PathVariable("id") Long id) {
		return reclamoService.getReclamoForCliente(authentication.getName(), id);
	}
}
