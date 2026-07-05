package com.sabore.socket;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;

import java.util.Map;

@Controller
@RequestMapping("/cliente")
public class FcmController {

    private final FcmService fcmService;

    FcmController(FcmService fcmService){
        this.fcmService = fcmService;
    }

    @PostMapping("/{id}/registrar-token")
    @AutorizadoPara(Rol.CLIENTE)
    public ResponseEntity<?> registrarToken(
            @PathVariable Long id,
            @AuthenticationPrincipal String email,
            @RequestBody Map<String, String> payload) {
            fcmService.registrarToken(id, email, payload);
            return ResponseEntity.ok().body(Map.of("mensaje", "Token actualizado con éxito"));
    }

}
