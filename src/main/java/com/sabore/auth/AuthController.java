/*
 * Controlador REST del módulo autenticación (POST /login).
 * Expone el login público que devuelve el token Bearer.
 */
package com.sabore.auth;

import com.sabore.usuario.NotificacionService;
import jakarta.mail.MessagingException;
import jakarta.validation.constraints.Email;
import org.springframework.web.bind.annotation.*;

import com.sabore.config.openapi.AutorizadoPara;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;


@RestController
@Tag(name = "Auth", description = "Inicio de sesión JWT")
@SecurityRequirements
public class AuthController {

	private final AuthService authService;
    private final NotificacionService notificacionService;

	public AuthController(AuthService authService, NotificacionService notificacionService) {
        this.authService = authService;
        this.notificacionService = notificacionService;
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
    public LoginResponseLocal loginLocal(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = LoginRequest.class),
                            examples = @ExampleObject(
                                    name = "local",
                                    value = "{\"email\":\"pizzeria@example.com\",\"password\":\"Secret1!\"}")))
            @Valid @RequestBody LoginRequest request) {
        return authService.loginLocal(request.email(), request.password());
    }

    @PostMapping("/login-admin")
    @AutorizadoPara(publico = true)
    @Operation(
            summary = "Iniciar sesión con administrador",
            description = "Devuelve un JWT cuyo subject es el email junto con los datos de perfil públicos del administrador.")
    public LoginResponseAdministrador loginAdmin(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = LoginRequest.class),
                            examples = @ExampleObject(
                                    name = "admin",
                                    value = "{\"email\":\"admin@sabore.com\",\"password\":\"sabore\"}")))
            @Valid @RequestBody LoginRequest request) {
        return authService.loginAdministrador(request.email(), request.password());
    }

    @PostMapping("/mail-verificacion")
    @AutorizadoPara(publico = true)
    @Operation(summary = "Enviar mail con codigo de verificación", description = "Genera codigo de un solo uso, asociado a un email de un usuario registrado, y lo envía a su dirección de correo.")
    public void enviarMailVerificacion(@RequestParam @Email String emailDestino) throws MessagingException {
        notificacionService.enviarMailVerificacion(emailDestino);
    }
    //Endpoint activar cuenta
    @PostMapping("/verificar-usuario")
    @AutorizadoPara(publico = true)
    @Operation(summary = "Activar usuario por código de verificación", description = "Recibe el codigo ingresado por el usuario y lo valida, si es correcto verifica su cuenta y lo elimina")
    public ActivacionResponse verificarUsuario(@Valid @RequestBody VerificarUsuarioDTO request){
        return authService.verificarUsuario(request);
    }
}
