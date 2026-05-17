/*
 * Controlador REST del módulo usuarios (ruta base /api/v1/users).
 * Expone registro público y operaciones protegidas por JWT sobre el usuario autenticado.
 */
package com.sabore.usuarios;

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

import com.sabore.usuarios.dto.CreateUsuarioRequest;
import com.sabore.usuarios.dto.UpdateUsuarioRequest;
import com.sabore.usuarios.dto.UsuarioResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Usuarios", description = "Registro de usuario y CRUD (lecturas/actualizaciones/bajas solo del propietario)")
public class UsuarioController {

	private final UsuarioService usuarioService;

	public UsuarioController(UsuarioService usuarioService) {
		this.usuarioService = usuarioService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@SecurityRequirements
	@Operation(summary = "Registro", description = "Crea un usuario (sin JWT). Luego usa POST /api/v1/auth/login para obtener un token.")
	public UsuarioResponse registerUsuario(@Valid @RequestBody CreateUsuarioRequest request) {
		return UsuarioResponse.from(usuarioService.registerUsuario(request.username(), request.password()));
	}

	@GetMapping
	@Operation(summary = "Listar usuarios", description = "Devuelve todos los usuarios (nunca se incluyen contraseñas).")
	public List<UsuarioResponse> getAllUsuarios() {
		return usuarioService.getAllUsuarios().stream().map(UsuarioResponse::from).toList();
	}

	@GetMapping("/me")
	@Operation(summary = "Usuario actual", description = "Resuelve el usuario autenticado desde el subject del JWT (username).")
	public UsuarioResponse getCurrentUsuario(Authentication authentication) {
		return UsuarioResponse.from(usuarioService.getUsuarioByUsername(authentication.getName()));
	}

	@GetMapping("/{id}")
	@Operation(summary = "Usuario por id", description = "Solo permitido si el subject del JWT coincide con el username de ese usuario.")
	public UsuarioResponse getUsuarioById(@PathVariable Long id, Authentication authentication) {
		return UsuarioResponse.from(usuarioService.getUsuarioByIdForOwner(id, authentication.getName()));
	}

	@PutMapping("/{id}")
	@Operation(summary = "Actualizar usuario", description = "Solo el propietario. Omite username/contraseña si no quieres cambiarlos.")
	public UsuarioResponse updateUsuario(
			@PathVariable Long id,
			@Valid @RequestBody UpdateUsuarioRequest request,
			Authentication authentication) {
		String newUsername = blankToNull(request.username());
		String newPassword = blankToNull(request.password());
		return UsuarioResponse.from(
				usuarioService.updateUsuario(id, authentication.getName(), newUsername, newPassword));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Eliminar usuario", description = "Solo el propietario.")
	public void deleteUsuario(@PathVariable Long id, Authentication authentication) {
		usuarioService.deleteUsuarioForOwner(id, authentication.getName());
	}

	private static String blankToNull(String s) {
		if (s == null || s.isBlank()) {
			return null;
		}
		return s.trim();
	}
}
