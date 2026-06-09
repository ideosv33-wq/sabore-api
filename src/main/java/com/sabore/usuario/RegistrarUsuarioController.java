/*
 * Controlador REST del módulo registrar usuario (POST /registrar-usuario).
 * Expone el registrar usuario público.
 */
package com.sabore.usuario;

import com.sabore.usuario.cliente.NewClienteDTO;
import com.sabore.usuario.local.NewLocalDTO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.http.MediaType;

import java.util.List;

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
            description = "Registra un nuevo local, su solicitud de habilitación y fotos de producto opcionales. "
                    + "Parts: datos (JSON con datos del local y descripción gastronómica), imagen (avatar opcional) "
                    + "e imagenes (fotos de producto opcionales; JPG/JPEG/PNG)."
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
            MultipartFile imagen,

            @io.swagger.v3.oas.annotations.Parameter(
                    description = "Fotos de producto para la solicitud (opcional)",
                    content = @io.swagger.v3.oas.annotations.media.Content(
                            mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
                            schema = @io.swagger.v3.oas.annotations.media.Schema(
                                    type = "string",
                                    format = "binary"
                            )
                    )
            )
            @RequestPart(value = "imagenes", required = false)
            List<MultipartFile> imagenes
    ) {
        return registrarUsuarioService.createLocal(request, imagen, imagenes);
    }
}