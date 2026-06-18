package com.sabore.usuario;

import com.sabore.exception.ImagenInvalidaException;
import com.sabore.exception.LocalNotFoundException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.usuario.local.LocalRepository;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController

public class FotoUsuarioController {

    private final FotoUsuarioService fotoUsuarioService;

    FotoUsuarioController(FotoUsuarioService fotoUsuarioService){
        this.fotoUsuarioService = fotoUsuarioService;
    }
    @GetMapping("locales/{id}/foto")
    public ResponseEntity<Resource> getFotoLocal(@PathVariable Long id) throws IOException {
        return buildFotoResponse(fotoUsuarioService.getFoto(id));
    }

    @GetMapping("clientes/{id}/foto")
    @Tag(name = "Cliente", description = "Endpoints bajo /clientes/** (rol CLIENTE)")
    @Operation(summary = "Descargar foto de cliente", description = "Devuelve la imagen de perfil del cliente indicado.")
    public ResponseEntity<Resource> getFotoCliente(@PathVariable Long id) throws IOException {
        return buildFotoResponse(fotoUsuarioService.getFoto(id));
    }

    private ResponseEntity<Resource> buildFotoResponse(Resource resource) throws IOException {
        String contentType = Files.probeContentType(Path.of(resource.getFilename()));
        if (contentType == null) {
            contentType = resource.getFilename().toLowerCase().endsWith(".png") ? "image/png" : "image/jpeg";
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .body(resource);
    }
}
