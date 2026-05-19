/*
 * Servicio de solicitudes de alta de locales: envío público, consulta del propietario y revisión admin.
 */
package com.sabore.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.model.Solicitud;
import com.sabore.model.SolicitudImagen;
import com.sabore.repository.SolicitudRepository;
import com.sabore.repository.UsuarioRepository;
import com.sabore.repository.AdministradorRepository;
import com.sabore.model.Local;
import com.sabore.repository.LocalRepository;
import com.sabore.util.ContrasenaTemporalGenerator;
import com.sabore.service.AlmacenamientoImagenesProductoSolicitudService;
import com.sabore.model.enums.EstadoLocal;
import com.sabore.model.enums.EstadoSolicitud;
import com.sabore.model.enums.MetodoPago;
import com.sabore.exception.EmailYaExisteException;
import com.sabore.exception.RutYaExisteException;
import com.sabore.exception.SolicitudNotFoundException;
import com.sabore.exception.SolicitudYaResueltaException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.dto.solicitud.CreateSolicitudLocalRequest;
import com.sabore.dto.solicitud.ReviewSolicitudRequest;

@Service
public class SolicitudLocalService {

	private final LocalRepository localRepository;
	private final SolicitudRepository solicitudRepository;
	private final UsuarioRepository usuarioRepository;
	private final AdministradorRepository administradorRepository;
	private final PasswordEncoder passwordEncoder;
	private final AlmacenamientoImagenesProductoSolicitudService almacenamientoImagenesProductoSolicitudService;
	private final ContrasenaTemporalGenerator contrasenaTemporalGenerator;
	private final NotificacionContrasenaPort notificacionContrasenaPort;

	public SolicitudLocalService(
			LocalRepository localRepository,
			SolicitudRepository solicitudRepository,
			UsuarioRepository usuarioRepository,
			AdministradorRepository administradorRepository,
			PasswordEncoder passwordEncoder,
			AlmacenamientoImagenesProductoSolicitudService almacenamientoImagenesProductoSolicitudService,
			ContrasenaTemporalGenerator contrasenaTemporalGenerator,
			NotificacionContrasenaPort notificacionContrasenaPort) {
		this.localRepository = localRepository;
		this.solicitudRepository = solicitudRepository;
		this.usuarioRepository = usuarioRepository;
		this.administradorRepository = administradorRepository;
		this.passwordEncoder = passwordEncoder;
		this.almacenamientoImagenesProductoSolicitudService = almacenamientoImagenesProductoSolicitudService;
		this.contrasenaTemporalGenerator = contrasenaTemporalGenerator;
		this.notificacionContrasenaPort = notificacionContrasenaPort;
	}

	@Transactional
	public Solicitud submitSolicitud(CreateSolicitudLocalRequest request, List<MultipartFile> imagenes) {
		String email = request.email().trim().toLowerCase();
		String rut = request.rut().trim();
		if (usuarioRepository.existsByEmail(email)) {
			throw new EmailYaExisteException("El email ya está en uso: " + email);
		}
		if (localRepository.existsByRut(rut)) {
			throw new RutYaExisteException("El RUT ya está registrado: " + rut);
		}

		String rawPassword = contrasenaTemporalGenerator.generate();
		Set<MetodoPago> metodos = request.metodosDePago() != null
				? new HashSet<>(request.metodosDePago())
				: Set.of(MetodoPago.EFECTIVO);

		Local local = new Local(
				email,
				passwordEncoder.encode(rawPassword),
				request.nombre().trim(),
				request.direccion().toDireccion(),
				request.razonSocial().trim(),
				rut,
				request.nombreBanco().trim(),
				request.cuentaBancaria().trim(),
				metodos,
				request.rangoKM(),
				request.precioKM());

		try {
			local = localRepository.save(local);
		}
		catch (DataIntegrityViolationException e) {
			throw mapIntegrityViolation(e, email, rut);
		}

		Solicitud solicitud = new Solicitud(local, request.descripcion().trim());
		solicitud = solicitudRepository.save(solicitud);

		List<String> rutas =
				almacenamientoImagenesProductoSolicitudService.storeImagenesProducto(solicitud.getId(), imagenes);
		int orden = 0;
		for (String ruta : rutas) {
			solicitud.addImagen(new SolicitudImagen(ruta, orden));
			orden++;
		}
		solicitud = solicitudRepository.save(solicitud);

		notificacionContrasenaPort.enviarContrasenaTemporal(email, rawPassword);
		return solicitud;
	}

	@Transactional(readOnly = true)
	public Solicitud getSolicitudForLocalOwner(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		assertLocalAccount(email);
		return solicitudRepository
				.findByLocalEmailWithLocalAndImagenes(email)
				.orElseThrow(() -> new SolicitudNotFoundException("No hay solicitud para el local: " + email));
	}

	@Transactional(readOnly = true)
	public List<Solicitud> listSolicitudesForAdmin(String principalEmail, EstadoSolicitud estado) {
		findAdministradorOrDeny(principalEmail);
		EstadoSolicitud filtro = estado != null ? estado : EstadoSolicitud.PENDIENTE;
		return solicitudRepository.findAllByEstadoWithLocalAndImagenes(filtro);
	}

	@Transactional(readOnly = true)
	public Solicitud getSolicitudByIdForAdmin(String principalEmail, Long solicitudId) {
		findAdministradorOrDeny(principalEmail);
		return solicitudRepository
				.findByIdWithLocalAndImagenes(solicitudId)
				.orElseThrow(() -> new SolicitudNotFoundException("Solicitud no encontrada: " + solicitudId));
	}

	@Transactional
	public Solicitud reviewSolicitud(String principalEmail, Long solicitudId, ReviewSolicitudRequest request) {
		findAdministradorOrDeny(principalEmail);

		Solicitud solicitud = solicitudRepository
				.findByIdWithLocalAndImagenes(solicitudId)
				.orElseThrow(() -> new SolicitudNotFoundException("Solicitud no encontrada: " + solicitudId));

		if (solicitud.getEstado() != EstadoSolicitud.PENDIENTE) {
			throw new SolicitudYaResueltaException("La solicitud ya fue resuelta");
		}

		solicitud.setEstado(request.estado());
		if (request.estado() == EstadoSolicitud.APROBADO) {
			solicitud.getLocal().setEstaHabilitado(EstadoLocal.HABILITADO);
		}
		else {
			solicitud.getLocal().setEstaHabilitado(EstadoLocal.BLOQUEADO);
		}
		localRepository.save(solicitud.getLocal());
		return solicitudRepository.save(solicitud);
	}

	@Transactional(readOnly = true)
	public Solicitud getSolicitudForMediaAccess(String principalEmail, Long solicitudId) {
		Solicitud solicitud = solicitudRepository
				.findByIdWithLocalAndImagenes(solicitudId)
				.orElseThrow(() -> new SolicitudNotFoundException("Solicitud no encontrada: " + solicitudId));
		String email = principalEmail.trim().toLowerCase();
		if (administradorRepository.findByEmail(email).isPresent()) {
			return solicitud;
		}
		if (solicitud.getLocal().getEmail().equals(email)) {
			return solicitud;
		}
		throw new AccessDeniedException("No tiene permiso para ver las imágenes de esta solicitud");
	}

	private void assertLocalAccount(String email) {
		Local local = localRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Local no encontrado: " + email));
		if (!local.getEmail().equals(email)) {
			throw new AccessDeniedException("Solo un local puede acceder a este recurso");
		}
	}

	private void findAdministradorOrDeny(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		administradorRepository
				.findByEmail(email)
				.orElseThrow(() -> {
					if (usuarioRepository.existsByEmail(email)) {
						return new AccessDeniedException("Solo un administrador puede acceder a este recurso");
					}
					return new UsuarioNotFoundException("Administrador no encontrado: " + email);
				});
	}

	private RuntimeException mapIntegrityViolation(
			DataIntegrityViolationException e, String email, String rut) {
		String message = e.getMostSpecificCause().getMessage();
		if (message != null && message.toLowerCase().contains("email")) {
			return new EmailYaExisteException("El email ya está en uso: " + email);
		}
		if (message != null && message.toLowerCase().contains("rut")) {
			return new RutYaExisteException("El RUT ya está registrado: " + rut);
		}
		return e;
	}
}
