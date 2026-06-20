/*
 * Controlador REST de gestión del catálogo global de categorías por el administrador.
 */
package com.sabore.categoria;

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
import com.sabore.enums.Rol;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/administradores/categorias")
@Tag(
		name = "Administrador",
		description = "Endpoints bajo /administradores/** (rol ADMINISTRADOR)")
public class CategoriaAdministradorController {

	private final CategoriaService categoriaService;

	public CategoriaAdministradorController(CategoriaService categoriaService) {
		this.categoriaService = categoriaService;
	}

	@GetMapping
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Listar categorías",
			description = "Devuelve todas las categorías del catálogo, incluidas las inactivas. "
					+ "Requiere JWT de administrador.")
	public List<CategoriaResponse> listCategorias(Authentication authentication) {
		return categoriaService.listAllForAdministrador(authentication.getName());
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Crear categoría",
			description = "Alta de una categoría global con nombre único (case-insensitive). "
					+ "Requiere JWT de administrador.")
	public CategoriaResponse createCategoria(
			@Valid @RequestBody NewCategoriaDTO request, Authentication authentication) {
		return categoriaService.createForAdministrador(authentication.getName(), request);
	}

	@PutMapping("/{id}")
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Modificar categoría",
			description = "Cambia el nombre de una categoría existente (mismas reglas de unicidad). "
					+ "Requiere JWT de administrador.")
	public CategoriaResponse updateCategoria(
			@PathVariable("id") Long id,
			@Valid @RequestBody UpdateCategoriaDTO request,
			Authentication authentication) {
		return categoriaService.updateForAdministrador(authentication.getName(), id, request);
	}

	@PutMapping("/{id}/activar")
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Reactivar categoría",
			description = "Marca la categoría como activa; vuelve a estar disponible para nuevos platos. "
					+ "Idempotente si ya estaba activa. Requiere JWT de administrador.")
	public CategoriaResponse activateCategoria(
			@PathVariable("id") Long id, Authentication authentication) {
		return categoriaService.activateForAdministrador(authentication.getName(), id);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Baja lógica de categoría",
			description = "Marca la categoría como inactiva; no elimina la fila ni desvincula platos existentes. "
					+ "Requiere JWT de administrador.")
	public void deactivateCategoria(@PathVariable("id") Long id, Authentication authentication) {
		categoriaService.deactivateForAdministrador(authentication.getName(), id);
	}
}
