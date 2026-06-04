package com.sabore.solicitud;

import com.sabore.util.ImagenArchivoSupport;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;

@Service
public class AlmacenamientoImagenSolicitudService {

    private final ImagenArchivoSupport imagenArchivoSupport;

    public AlmacenamientoImagenSolicitudService(ImagenArchivoSupport imagenArchivoSupport) {
        this.imagenArchivoSupport = imagenArchivoSupport;
    }

    public String storeImagenSolicitud(Long localId, Long solicitudId, int orden, MultipartFile file) {
        String extension = ImagenArchivoSupport.resolveExtension(file);
        String relativePath = "locales/" + localId + "/solicitudes/" + solicitudId + "/" + orden + "." + extension;
        return imagenArchivoSupport.saveImage(file, relativePath);
    }

    public Path readImagenSolicitud(String relativePath) {
        return imagenArchivoSupport.readImage(relativePath);
    }

    public void deleteImagenIfExists(String relativePath) {
        imagenArchivoSupport.deleteIfExists(relativePath);
    }
}