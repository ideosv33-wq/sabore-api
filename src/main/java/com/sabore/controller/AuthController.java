/*
 * Controlador REST del módulo autenticación (POST /login).
 * Expone el login público que devuelve el token Bearer.
 */
package com.sabore.controller;

import com.mailjet.client.errors.MailjetException;
import com.sabore.dto.auth.*;
import com.sabore.dto.registro.RegistroResponse;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.service.NotificacionService;
import jakarta.mail.MessagingException;
import jakarta.validation.constraints.Email;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.sabore.service.AuthService;
import com.sabore.config.openapi.AutorizadoPara;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;


@RestController
@RequestMapping("/auth")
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
    public LoginResponseLocal loginLocal(@Valid @RequestBody LoginRequest request) {
        return authService.loginLocal(request.email(), request.password());
    }

    @PostMapping("/mail-activacion")
    @AutorizadoPara(publico = true)
    @Operation(summary = "Enviar mail con codigo de activación", description = "Genera codigo de un solo uso, asociado a un email de un usuario registrado, y lo envía a su dirección de correo.")
    public ResponseEntity<String> enviarMailActivacion(@RequestParam @Email String emailDestino){
        try{
            notificacionService.enviarMailActivacion(emailDestino);
            return new ResponseEntity<>("Código enviado", HttpStatus.OK);
        }catch(MessagingException e){
            e.printStackTrace();
            return new ResponseEntity<>("Error al enviar el mail", HttpStatus.INTERNAL_SERVER_ERROR);
        }catch(UsuarioNotFoundException e){
            return new ResponseEntity<>("Usuario no encontrado", HttpStatus.NOT_FOUND);
        }
    }
    //Endpoint activar cuenta
    @PostMapping("/activar-usuario")
    @AutorizadoPara(publico = true)
    @Operation(summary = "Activar usuario por código de activación", description = "Recibe el codigo ingresado por el usuario y lo valida, si es correcto activa su cuenta y lo elimina")
    public ActivacionResponse activarUsuario(@Valid @RequestBody ActivarUsuarioDTO request){
        return authService.ActivarUsuario(request);
    }
}
