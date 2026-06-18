package com.sabore.usuario;

import com.sabore.exception.ImagenInvalidaException;
import com.sabore.exception.UsuarioNotFoundException;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;

@Service
public class FotoUsuarioService {

    private final UsuarioRepository usuarioRepository;

    FotoUsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public Resource getFoto(Long id) throws IOException {
        if (!usuarioRepository.existsById(id)) {
            throw new UsuarioNotFoundException("Usuario no encontrado");
        }

        String fotoPath = usuarioRepository.findFotoPathById(id);
        if (fotoPath == null || fotoPath.isBlank()) {
            fotoPath = "default.jpg";
        }

        Resource resource = new UrlResource(Path.of("/app/imagenes/").resolve(fotoPath).toUri());

        if (!resource.exists() || !resource.isReadable()) {
            throw new ImagenInvalidaException("Imagen no encontrada");
        }

        return resource;
    }
}