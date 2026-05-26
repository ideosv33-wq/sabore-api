/*
 * Servicio de aplicación del módulo solicitudes de habilitación de local.
 */
package com.sabore.service;

import com.sabore.dto.solicitud.NewSolicitudDTO;
import com.sabore.dto.solicitud.SolicitudDetalleResponse;
import com.sabore.dto.solicitud.SolicitudResumenResponse;
import com.sabore.dto.solicitud.SolicitudResponse;
import com.sabore.exception.SolicitudNotFoundException;
import com.sabore.exception.SolicitudYaResueltaException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.model.Local;
import com.sabore.model.Solicitud;
import com.sabore.model.SolicitudImagen;
import com.sabore.model.Usuario;
import com.sabore.model.enums.EstadoLocal;
import com.sabore.model.enums.EstadoSolicitud;
import com.sabore.model.enums.Rol;
import com.sabore.repository.LocalRepository;
import com.sabore.repository.SolicitudRepository;
import com.sabore.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.Comparator;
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

    @Transactional(readOnly = true)
    public List<SolicitudResumenResponse> listSolicitudesForAdministrador(
            String principalEmail, EstadoSolicitud estado) {
        assertAdministrador(principalEmail);
        return solicitudRepository.findAllByEstadoWithLocalAndImagenes(estado).stream()
                .sorted(Comparator.comparing(Solicitud::getCreadoEn).reversed())
                .map(SolicitudResumenResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public SolicitudDetalleResponse getSolicitudByIdForAdministrador(String principalEmail, Long id) {
        assertAdministrador(principalEmail);
        Solicitud solicitud = solicitudRepository
                .findByIdWithLocalAndImagenes(id)
                .orElseThrow(() -> new SolicitudNotFoundException("Solicitud no encontrada: " + id));
        return SolicitudDetalleResponse.from(solicitud);
    }

    @Transactional(readOnly = true)
    public ImagenPathHolder getSolicitudImagenPathForAdministrador(
            String principalEmail, Long solicitudId, int orden) {
        assertAdministrador(principalEmail);
        Solicitud solicitud = solicitudRepository
                .findByIdWithLocalAndImagenes(solicitudId)
                .orElseThrow(() -> new SolicitudNotFoundException("Solicitud no encontrada: " + solicitudId));
        SolicitudImagen imagen = solicitud.getImagenes().stream()
                .filter(img -> img.getOrden() == orden)
                .findFirst()
                .orElseThrow(() -> new SolicitudNotFoundException(
                        "Imagen de solicitud no encontrada: orden " + orden));
        return new ImagenPathHolder(
                almacenamientoImagenSolicitudService.readImagenSolicitud(imagen.getRutaRelativa()),
                imagen.getRutaRelativa());
    }

    @Transactional
    public SolicitudDetalleResponse approveSolicitudForAdministrador(String principalEmail, Long id) {
        return resolveSolicitudForAdministrador(principalEmail, id, EstadoSolicitud.APROBADO);
    }

    @Transactional
    public SolicitudDetalleResponse refuseSolicitudForAdministrador(String principalEmail, Long id) {
        return resolveSolicitudForAdministrador(principalEmail, id, EstadoSolicitud.RECHAZADO);
    }

    private SolicitudDetalleResponse resolveSolicitudForAdministrador(
            String principalEmail, Long id, EstadoSolicitud estadoResolucion) {
        assertAdministrador(principalEmail);
        Solicitud solicitud = solicitudRepository
                .findByIdWithLocalAndImagenes(id)
                .orElseThrow(() -> new SolicitudNotFoundException("Solicitud no encontrada: " + id));
        if (solicitud.getEstado() != EstadoSolicitud.PENDIENTE) {
            throw new SolicitudYaResueltaException(
                    "La solicitud ya fue resuelta con estado: " + solicitud.getEstado());
        }
        solicitud.setEstado(estadoResolucion);
        Local local = solicitud.getLocal();
        if (estadoResolucion == EstadoSolicitud.APROBADO) {
            local.setEstaHabilitado(EstadoLocal.HABILITADO);
            localRepository.save(local);
        }
        solicitud = solicitudRepository.save(solicitud);
        notificacionService.notifyResolucionSolicitud(local.getEmail(), estadoResolucion);
        return SolicitudDetalleResponse.from(solicitud);
    }

    private void assertAdministrador(String principalEmail) {
        String email = principalEmail.trim().toLowerCase();
        Usuario usuario = usuarioRepository
                .findByEmail(email)
                .orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado: " + email));
        if (usuario.getRol() != Rol.ADMINISTRADOR) {
            throw new AccessDeniedException("Solo un administrador puede acceder a este recurso");
        }
    }

    public record ImagenPathHolder(Path path, String rutaRelativa) {
    }
}