/*
 * Controlador REST del local autenticado: perfil y disponibilidad operativa (CU-L3).
 */
package com.sabore.controller;

import com.sabore.dto.local.FilterSimpleLocalDTO;
import com.sabore.dto.local.SimpleLocalDTO;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.dto.local.LocalResponse;
import com.sabore.model.enums.Rol;
import com.sabore.service.LocalService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

@RestController
@RequestMapping("/cliente")
@Tag(name = "Cliente", description = "Metodos disponibles para clientes")
public class ClienteController {

    private final LocalService localService;

    public ClienteController(LocalService localService) {
        this.localService = localService;
    }

    @PostMapping("/locales")
    @Operation(summary = "Obtener locales disponibles", description = "Retorna los locales filtrados según criterios del cliente autenticado")
    @AutorizadoPara(Rol.CLIENTE)
    public ResponseEntity<Page<SimpleLocalDTO>> getLocalesForCliente(
            @AuthenticationPrincipal String email,
            @RequestBody FilterSimpleLocalDTO filtro,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(localService.getLocalesForCliente(email, filtro, pageable));
    }

}
