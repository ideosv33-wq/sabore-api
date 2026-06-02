/*
 * Controlador REST del módulo registrar usuario (POST /registrar-usuario).
 * Expone el registrar usuario público.
 */
package com.sabore.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;

import com.sabore.service.RegistrarUsuarioService;
import com.sabore.dto.cliente.NewClienteDTO;
import com.sabore.dto.local.NewLocalDTO;
import com.sabore.dto.registro.RegistroResponse;
import com.sabore.config.openapi.AutorizadoPara;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@Tag(name = "Registrar Usuario", description = "Registrar usuario")
public class RegistrarUsuarioController {

    private final RegistrarUsuarioService registrarUsuarioService;

    public RegistrarUsuarioController(RegistrarUsuarioService registrarUsuarioService) {
        this.registrarUsuarioService = registrarUsuarioService;
    }

    @PostMapping(value = "/registrar-cliente", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @AutorizadoPara(publico = true)
    @SecurityRequirements
    @Operation(summary = "Registrar un cliente",
            description = "Registra un nuevo cliente con imagen opcional"
    )
    public RegistroResponse createCliente(
            @io.swagger.v3.oas.annotations.Parameter(
                    content = @io.swagger.v3.oas.annotations.media.Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @io.swagger.v3.oas.annotations.media.Schema(
                                    implementation = NewClienteDTO.class
                            )
                    )
            )
            @Valid
            @RequestPart("datos")
            NewClienteDTO request,

            @io.swagger.v3.oas.annotations.Parameter(
                    description = "Archivo de imagen opcional",
                    content = @io.swagger.v3.oas.annotations.media.Content(
                            mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
                            schema = @io.swagger.v3.oas.annotations.media.Schema(
                                    type = "string",
                                    format = "binary"
                            )
                    )
            )
            @RequestPart(value = "imagen", required = false)
            MultipartFile imagen
    ) {
        return registrarUsuarioService.createCliente(request, imagen);
    }


    @PostMapping(value = "/registrar-local", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @AutorizadoPara(publico = true)
    @SecurityRequirements
    @Operation(summary = "Registrar un local",
            description = "Registra un nuevo local con imagen opcional"
    )
    public RegistroResponse createLocal(
            @io.swagger.v3.oas.annotations.Parameter(
                    content = @io.swagger.v3.oas.annotations.media.Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @io.swagger.v3.oas.annotations.media.Schema(
                                    implementation = NewLocalDTO.class
                            )
                    )
            )
            @Valid
            @RequestPart("datos")
            NewLocalDTO request,

            @io.swagger.v3.oas.annotations.Parameter(
                    description = "Archivo de imagen opcional",
                    content = @io.swagger.v3.oas.annotations.media.Content(
                            mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
                            schema = @io.swagger.v3.oas.annotations.media.Schema(
                                    type = "string",
                                    format = "binary"
                            )
                    )
            )
            @RequestPart(value = "imagen", required = false)
            MultipartFile imagen
    ) {
        return registrarUsuarioService.createLocal(request, imagen);
    }
}