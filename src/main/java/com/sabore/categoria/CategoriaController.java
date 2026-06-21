/*
 * Controlador REST del catálogo global de categorías para locales (GET /categorias).
 */
package com.sabore.categoria;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/categorias")
@Tag(name = "Categorías", description = "Catálogo global de categorías activas para el menú del local")
public class CategoriaController {

	private final CategoriaService categoriaService;

	public CategoriaController(CategoriaService categoriaService) {
		this.categoriaService = categoriaService;
	}

	@GetMapping
	@AutorizadoPara({Rol.LOCAL, Rol.CLIENTE})
	@Operation(
			summary = "Listar categorías activas",
			description = "Devuelve las categorías globales activas ordenadas por nombre (roles LOCAL y CLIENTE).")
	public List<CategoriaResponse> listCategorias(Authentication authentication) {
		return categoriaService.listActivas(authentication.getName());
	}
}
