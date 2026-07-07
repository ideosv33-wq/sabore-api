package com.sabore.socket;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;

import jakarta.validation.Valid;

import java.util.Map;

@RestController
@RequestMapping("/clientes/yo")
public class FcmController {

    private final FcmService fcmService;

    FcmController(FcmService fcmService){
        this.fcmService = fcmService;
    }

    @PostMapping("/registrar-token")
    @AutorizadoPara(Rol.CLIENTE)
    public ResponseEntity<?> registrarToken(
            @AuthenticationPrincipal String email,
            @Valid @RequestBody RegistrarTokenFcmRequest request) {
            fcmService.registrarToken(email, request.token());
            return ResponseEntity.ok().body(Map.of("mensaje", "Token actualizado con éxito"));
    }

    @DeleteMapping("/registrar-token")
    @AutorizadoPara(Rol.CLIENTE)
    public ResponseEntity<?> eliminarToken(
            @AuthenticationPrincipal String email) {
            fcmService.eliminarToken(email);
            return ResponseEntity.ok().body(Map.of("mensaje", "Token eliminado con éxito"));
    }

}
