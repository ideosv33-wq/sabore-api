/*
 * Servicio de aplicación del módulo solicitudes de habilitación de local.
 */
package com.sabore.service;

import com.sabore.dto.solicitud.NewSolicitudDTO;
import com.sabore.dto.solicitud.SolicitudResponse;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.model.Local;
import com.sabore.model.Solicitud;
import com.sabore.model.SolicitudImagen;
import com.sabore.repository.LocalRepository;
import com.sabore.repository.SolicitudRepository;
import com.sabore.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.sabore.util.ImagenArchivoSupport;
import com.sabore.service.NotificacionService;

import java.util.List;

@Service
public class SolicitudLocalService {

    private final LocalRepository localRepository;
    private final UsuarioRepository usuarioRepository;
    private final SolicitudRepository solicitudRepository;
    private final AlmacenamientoImagenSolicitudService almacenamientoImagenSolicitudService;
    private final NotificacionService notificacionService;

    public SolicitudLocalService(
            LocalRepository localRepository,
            UsuarioRepository usuarioRepository,
            SolicitudRepository solicitudRepository,
            AlmacenamientoImagenSolicitudService almacenamientoImagenSolicitudService,
             NotificacionService notificacionService) {
        this.localRepository = localRepository;
        this.usuarioRepository = usuarioRepository;
        this.solicitudRepository = solicitudRepository;
        this.almacenamientoImagenSolicitudService = almacenamientoImagenSolicitudService;
        this.notificacionService = notificacionService;
    }

    @Transactional
    public SolicitudResponse createSolicitud(
            Authentication authentication,
            NewSolicitudDTO datos,
            List<MultipartFile> imagenes) {
        String email = authentication.getName().trim().toLowerCase();

        Local local = localRepository
                .findByEmail(email)
                .orElseThrow(() -> new UsuarioNotFoundException(
                    "Local no encontrado: " + email));
        boolean yaExiste = solicitudRepository.existsByLocalAndEstado(local, Estado.PENDIENTE);


        Solicitud solicitud = new Solicitud(local, datos.descripcion().trim());
        solicitud = solicitudRepository.save(solicitud);
        if (imagenes != null && !imagenes.isEmpty()) {
            for (int i = 0; i < imagenes.size(); i++) {
                MultipartFile file = imagenes.get(i);
                String ruta = almacenamientoImagenSolicitudService
                        .storeImagenSolicitud(local.getId(), solicitud.getId(), i, file);
                SolicitudImagen imagen = new SolicitudImagen(ruta, i);
                imagen.setSolicitud(solicitud);
                solicitud.getImagenes().add(imagen);
            }
            solicitud = solicitudRepository.save(solicitud);
        }
        notificacionService.notifyCreacionSolicitud(email);
        return SolicitudResponse.from(solicitud);
    }
}