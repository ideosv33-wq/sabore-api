/*
 * Controlador REST de solicitudes de habilitación del local (/locales/solicitud).
 */
package com.sabore.controller;

import java.util.List;

import com.sabore.dto.solicitud.NewSolicitudDTO;
import com.sabore.dto.solicitud.SolicitudResponse;
import com.sabore.service.SolicitudLocalService;
import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.model.enums.Rol;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/locales/solicitud")
@Tag(name = "Solicitud de habilitación", description = "Crear solicitud de habilitación del local autenticado")
public class SolicitudLocalController {

    private final SolicitudLocalService solicitudService;

    public SolicitudLocalController(SolicitudLocalService solicitudService) {
        this.solicitudService = solicitudService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @AutorizadoPara(Rol.LOCAL)
    @Operation(
        summary = "Crear solicitud",
        description = "Registra una solicitud de habilitación para el local autenticado. Partes: datos (JSON) e imágenes (JPG/JPEG/PNG, máx. 30, 10 MB cada una)."
    )
    public SolicitudResponse createSolicitud(
        @Parameter(
            content = @Content(
                mediaType = MediaType.APPLICATION_JSON_VALUE,
                schema = @Schema(implementation = NewSolicitudDTO.class)
            )
        )
        @Valid @RequestPart("datos") NewSolicitudDTO datos,

        @Parameter(
            content = @Content(
                mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE,
                schema = @Schema(type = "string", format = "binary")
            )
        )
        @RequestPart(value = "imagenes", required = false) List<MultipartFile> imagenes,

        Authentication authentication
    ) {
        return solicitudService.createSolicitud(authentication, datos, imagenes);
    }
}
