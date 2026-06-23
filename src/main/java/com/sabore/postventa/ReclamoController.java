/*
 * Controlador REST de reclamos del local autenticado: listado, detalle y actualización de estado.
 */
package com.sabore.postventa;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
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
@RequestMapping("/reclamos")
@Tag(name = "Postventa (local)", description = "Reclamos gestionados por el local bajo /reclamos")
public class ReclamoController {

	private final ReclamoService reclamoService;

	public ReclamoController(ReclamoService reclamoService) {
		this.reclamoService = reclamoService;
	}

	@GetMapping
	@AutorizadoPara(Rol.LOCAL)
	@Operation(summary = "Listar reclamos del local", description = "Listado paginado con filtro opcional por estado.")
	public Page<ReclamoSimpleResponse> getReclamosLocal(
			Authentication authentication,
			@RequestParam(required = false) EstadoReclamo estado,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		Pageable pageable = PageRequest.of(page, size);
		return reclamoService.getReclamosLocal(authentication.getName(), estado, pageable);
	}

	@PutMapping("/{reclamoId}/estado")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(summary = "Actualizar estado de reclamo")
	public void updateEstadoReclamo(
			Authentication authentication,
			@PathVariable Long reclamoId,
			@RequestBody @Valid UpdateReclamoDTO updateDTO) {
		reclamoService.updateEstadoReclamo(
				authentication.getName(), reclamoId, updateDTO.getEstadoReclamo(), updateDTO.getRespuestaLocal());
	}

	@GetMapping("/local/{reclamoId}")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(summary = "Detalle de reclamo del local")
	public ReclamoResponse getReclamoForLocal(Authentication authentication, @PathVariable Long reclamoId) {
		return reclamoService.getReclamoForLocal(authentication.getName(), reclamoId);
	}
}
