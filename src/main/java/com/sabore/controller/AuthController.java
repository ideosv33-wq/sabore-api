/*
 * Controlador REST del módulo autenticación (POST /login).
 * Expone el login público que devuelve el token Bearer.
 */
package com.sabore.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.service.AuthService;
import com.sabore.dto.auth.LoginRequest;
import com.sabore.dto.auth.LoginResponseCliente;
import com.sabore.dto.auth.LoginResponseLocal;
import com.sabore.config.openapi.AutorizadoPara;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;


@RestController
@Tag(name = "Auth", description = "Inicio de sesión JWT")
@SecurityRequirements
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	// Endpoint para iniciar sesión
    @PostMapping("/login")
    @AutorizadoPara(publico = true)
    @Operation(summary = "Iniciar sesión", description = "Devuelve un JWT cuyo subject es el email junto con los datos de perfil públicos.")
    public LoginResponseCliente login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request.email(), request.password());
    }

    @PostMapping("/login-local")
    @AutorizadoPara(publico = true)
    @Operation(summary = "Iniciar sesión con local", description = "Devuelve un JWT cuyo subject es el email junto con los datos de perfil públicos.")
    public LoginResponseLocal loginLocal(@Valid @RequestBody LoginRequest request) {
        return authService.loginLocal(request.email(), request.password());
    }
}
