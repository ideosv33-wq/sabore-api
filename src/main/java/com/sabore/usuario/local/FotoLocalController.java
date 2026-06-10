package com.sabore.usuario.local;

import com.sabore.exception.ImagenInvalidaException;
import com.sabore.exception.LocalNotFoundException;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
@RequestMapping("/locales")

public class FotoLocalController {

    private final LocalRepository localRepository;

    FotoLocalController(LocalRepository localRepository){
        this.localRepository = localRepository;
    }

    @GetMapping("/{id}/foto")
    public ResponseEntity<Resource> getFotoLocal(@PathVariable Long id) throws IOException {

        if (!localRepository.existsById(id)) {
            throw new LocalNotFoundException("Local no encontrado");
        }

        String fotoPath = localRepository.findFotoPathById(id);
        if (fotoPath == null || fotoPath.isBlank()) {
            fotoPath = "default.jpg";
        }
        Resource resource = new UrlResource(Path.of("/app/imagenes/").resolve(fotoPath).toUri());

        if (!resource.exists() || !resource.isReadable()) {
            throw new ImagenInvalidaException("Imagen no encontrada");
        }

        String contentType = Files.probeContentType(Path.of(fotoPath));
        if (contentType == null) {
            contentType = fotoPath.toLowerCase().endsWith(".png") ? "image/png" : "image/jpeg";
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .body(resource);
    }
}
