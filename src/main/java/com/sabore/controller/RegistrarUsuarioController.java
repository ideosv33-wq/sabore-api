/*
 * Controlador REST del módulo registrar usuario (POST /registrar-usuario).
 * Expone el registrar usuario público que devuelve el token Bearer.
 */
package com.sabore.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.service.RegistrarUsuarioService;
import com.sabore.dto.cliente.NewClienteDTO;
import org.springframework.http.ResponseEntity;

import com.sabore.config.openapi.AutorizadoPara;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@Tag(name = "Registrar Usuario", description = "Registrar usuario")
@SecurityRequirements
public class RegistrarUsuarioController {

	private final RegistrarUsuarioService registrarUsuarioService;

	public RegistrarUsuarioController(RegistrarUsuarioService registrarUsuarioService) {
		this.registrarUsuarioService = registrarUsuarioService;
	}

	@PostMapping("/registrar")
	@AutorizadoPara(publico = true)
	@Operation(summary = "Registrar usuario", description = "Registra un nuevo usuario")
	
	public ResponseEntity<Void> createCliente(@Valid @RequestBody NewClienteDTO request) {
		registrarUsuarioService.createCliente(request);

		// OK handshake
		return ResponseEntity.noContent().build();
	}
}