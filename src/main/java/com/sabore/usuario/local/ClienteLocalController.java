/*
 * Controlador REST del listado de clientes del local autenticado (/locales/yo/clientes).
 */
package com.sabore.usuario.local;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.ClienteDelLocalOrdenamiento;
import com.sabore.enums.Departamento;
import com.sabore.enums.RangoPedidos;
import com.sabore.enums.Rol;
import com.sabore.usuario.ConfigUsuarioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/locales/yo/clientes")
@Tag(name = "Clientes del local", description = "Listado de clientes del local autenticado")
public class ClienteLocalController {

	private final ConfigUsuarioService configUsuarioService;

	public ClienteLocalController(ConfigUsuarioService configUsuarioService) {
		this.configUsuarioService = configUsuarioService;
	}

	@GetMapping
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Listar clientes del local",
			description = "Devuelve, paginado, los clientes con al menos un pedido ENTREGADO en el local "
					+ "autenticado. Filtros opcionales: departamento y rango (HASTA_5, MAS_DE_5, MAS_DE_20 "
					+ "según la cantidad de pedidos entregados). Orden: NOMBRE_ASC (default), NOMBRE_DESC, "
					+ "CANTIDAD_ASC, CANTIDAD_DESC.")
	public ResponseEntity<Page<ClienteDelLocalResponse>> listarClientesDelLocal(
			@AuthenticationPrincipal String email,
			@RequestParam(required = false) Departamento departamento,
			@RequestParam(required = false) RangoPedidos rango,
			@RequestParam(required = false) ClienteDelLocalOrdenamiento orden,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		Pageable pageable = PageRequest.of(page, size);
		return ResponseEntity.ok(
				configUsuarioService.getClientesDelLocal(email, departamento, rango, orden, pageable));
	}
}
