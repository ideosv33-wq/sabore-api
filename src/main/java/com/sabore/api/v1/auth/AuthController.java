package com.sabore.api.v1.auth;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Auth", description = "Inicio de sesión JWT")
@SecurityRequirements
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/login")
	@Operation(summary = "Iniciar sesión", description = "Devuelve un JWT cuyo subject es el nombre de usuario. Úsalo como Bearer en /api/**.")
	public LoginResponse login(@Valid @RequestBody LoginRequest request) {
		var result = authService.login(request.username(), request.password());
		return new LoginResponse(result.accessToken(), "Bearer", result.expiresInMs());
	}
}
