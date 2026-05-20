/*
 * Controlador REST del módulo registrar usuario (POST /registrar-usuario).
 * Expone el registrar usuario público.
 */
package com.sabore.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;

import com.sabore.service.RegistrarUsuarioService;
import com.sabore.dto.cliente.NewClienteDTO;
import org.springframework.http.ResponseEntity;

import com.sabore.config.openapi.AutorizadoPara;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

// Cambiamos la importación de LoginResponse por tu nuevo RegistroResponse
import com.sabore.dto.registro.RegistroResponse;

@RestController
@Tag(name = "Registrar Usuario", description = "Registrar usuario")
// REMOVED @SecurityRequirements from here so Swagger can send tokens when needed
public class RegistrarUsuarioController {

    private final RegistrarUsuarioService registrarUsuarioService;

    public RegistrarUsuarioController(RegistrarUsuarioService registrarUsuarioService) {
        this.registrarUsuarioService = registrarUsuarioService;
    }
    
    @PostMapping("/registrar-cliente")
    @AutorizadoPara(publico = true)
    @SecurityRequirements // Keeps this specific endpoint public in Swagger
    @Operation(summary = "Registrar un cliente", description = "Registra un nuevo cliente")
    public RegistroResponse createCliente(@Valid @RequestBody NewClienteDTO request) {
        return registrarUsuarioService.createCliente(request);
    }

    @PostMapping(
        value = "/registrar-imagen",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )

    @AutorizadoPara(publico = false)
    public ResponseEntity<Void> uploadImagen(
        @io.swagger.v3.oas.annotations.Parameter(
            description = "Archivo de imagen a subir",
            required = true,
            schema = @io.swagger.v3.oas.annotations.media.Schema(type = "string", format = "binary")
        )
        @RequestPart("imagen") MultipartFile imagen
    ) {
        registrarUsuarioService.uploadImagen(
            SecurityContextHolder.getContext().getAuthentication().getName(),
            imagen
        );

        return ResponseEntity.noContent().build();
    }

    /*@PostMapping("/registrar-local")
    @AutorizadoPara(publico = true)
    @Operation(summary = "Registrar un local", description = "Registra un nuevo local")
    public ResponseEntity<Void> createLocal(@Valid @RequestBody NewLocalDTO request) {
        registrarUsuarioService.createLocal(request);

        // OK handshake
        return ResponseEntity.noContent().build();
    }*/

}