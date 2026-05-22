/*
 * Controlador REST del catálogo global de categorías (GET /categorias).
 */
package com.sabore.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.dto.categoria.CategoriaResponse;
import com.sabore.model.enums.Rol;
import com.sabore.service.CategoriaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/categorias")
@Tag(name = "Categorías", description = "Catálogo global de categorías para el menú del local")
public class CategoriaController {

	private final CategoriaService categoriaService;

	public CategoriaController(CategoriaService categoriaService) {
		this.categoriaService = categoriaService;
	}

	@GetMapping
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Listar categorías",
			description = "Devuelve todas las categorías globales ordenadas por nombre (rol LOCAL).")
	public List<CategoriaResponse> listCategorias(Authentication authentication) {
		return categoriaService.listAllForLocal(authentication.getName());
	}
}
