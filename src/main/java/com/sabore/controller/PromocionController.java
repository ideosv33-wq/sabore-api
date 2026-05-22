/*
 * Controlador REST de promociones del local autenticado (/locales/yo/promociones).
 */
package com.sabore.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.dto.promocion.NewPromocionDTO;
import com.sabore.dto.promocion.PromocionResponse;
import com.sabore.dto.promocion.UpdatePromocionDTO;
import com.sabore.model.enums.Rol;
import com.sabore.service.PromocionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/locales/yo/promociones")
@Tag(name = "Promociones del local", description = "CRUD de promociones del local autenticado")
public class PromocionController {

	private final PromocionService promocionService;

	public PromocionController(PromocionService promocionService) {
		this.promocionService = promocionService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@AutorizadoPara(Rol.LOCAL)
	@Operation(summary = "Crear promoción", description = "Alta de una promoción asociada al local autenticado.")
	public PromocionResponse createPromocion(
			@Valid @RequestBody NewPromocionDTO request, Authentication authentication) {
		return promocionService.createPromocion(authentication.getName(), request);
	}

	@GetMapping
	@AutorizadoPara(Rol.LOCAL)
	@Operation(summary = "Listar promociones", description = "Lista las promociones del local autenticado.")
	public List<PromocionResponse> listPromociones(Authentication authentication) {
		return promocionService.listPromocionesForOwner(authentication.getName());
	}

	@GetMapping("/{id}")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(summary = "Detalle de promoción", description = "Obtiene una promoción del local autenticado.")
	public PromocionResponse getPromocion(@PathVariable("id") Long id, Authentication authentication) {
		return promocionService.getPromocionByIdForOwner(authentication.getName(), id);
	}

	@PutMapping("/{id}")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(summary = "Actualizar promoción", description = "Actualización parcial de una promoción del local.")
	public PromocionResponse updatePromocion(
			@PathVariable("id") Long id,
			@Valid @RequestBody UpdatePromocionDTO request,
			Authentication authentication) {
		return promocionService.updatePromocionForOwner(authentication.getName(), id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@AutorizadoPara(Rol.LOCAL)
	@Operation(summary = "Eliminar promoción", description = "Elimina una promoción del local autenticado.")
	public void deletePromocion(@PathVariable("id") Long id, Authentication authentication) {
		promocionService.deletePromocionForOwner(authentication.getName(), id);
	}
}
