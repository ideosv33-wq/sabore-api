/*
  Servicio de aplicación del módulo notificación.
 */

package com.sabore.usuario;

import com.sabore.usuario.cliente.Cliente;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import com.sabore.exception.ClienteYaVerificadoException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.enums.EstadoSolicitud;

@Service
public class NotificacionService {

    private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);

    private final JavaMailSender mailSender;
    private final UsuarioRepository usuarioRepository;
    private final CodigoActivacionRepository codigoActivacionRepository;
    private final String mailFrom;

    public NotificacionService(
            JavaMailSender mailSender,
            UsuarioRepository usuarioRepository,
            CodigoActivacionRepository codigoActivacionRepository,
            @Value("${spring.mail.username}") String mailFrom) {
        this.mailSender = mailSender;
        this.usuarioRepository = usuarioRepository;
        this.codigoActivacionRepository = codigoActivacionRepository;
        this.mailFrom = mailFrom;
    }

    // ── Locales ──────────────────────────────────────────────

    public void notifyCreacionSolicitud(String email) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(email);
        message.setSubject("Tu solicitud de habilitación está en revisión - Sabore");
        message.setText("Hola,\n\nGracias por registrarte en Sabore...\n\nEl equipo de Sabore");
        sendSafely(message, email);
    }

    public void notifyNuevoPedido(String emailLocal, Long pedidoId) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(emailLocal);
        message.setSubject("Nuevo pedido recibido - Sabore");
        message.setText("Hola,\n\nRecibiste un nuevo pedido (#" + pedidoId
                + ") con el pago confirmado. Ingresá a Sabore para gestionarlo.\n\nEl equipo de Sabore");
        sendSafely(message, emailLocal);
    }

    public void notifyResolucionSolicitud(String emailDestino, EstadoSolicitud resolucion) {
        if (resolucion == EstadoSolicitud.APROBADO) {
            sendResolucionSafely(emailDestino,
                "Tu local fue aprobado - Sabore",
                "Hola,\n\nTu solicitud fue aprobada...\n\nEl equipo de Sabore");
        } else if (resolucion == EstadoSolicitud.RECHAZADO) {
            sendResolucionSafely(emailDestino,
                "Resolución de tu solicitud - Sabore",
                "Hola,\n\nLamentamos informarte que tu solicitud no fue aprobada...\n\nEl equipo de Sabore");
        }
    }

    // ── Clientes ─────────────────────────────────────────────

    @Transactional
    public void enviarMailVerificacion(String emailDestino) throws MessagingException {
        Usuario user = usuarioRepository.findByEmail(emailDestino)
                .orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado"));

        if (!(user instanceof Cliente cliente)) {
            throw new IllegalArgumentException("Cliente no encontrado: " + emailDestino);
        }
        if (cliente.isVerificado()) {
            throw new ClienteYaVerificadoException("El cliente ya está verificado");
        }

        codigoActivacionRepository.findByUsuario(user)
                .ifPresent(codigoActivacionRepository::delete);

        CodigoVerificacion nuevoCodigo = new CodigoVerificacion();
        nuevoCodigo.setUsuario(user);
        codigoActivacionRepository.save(nuevoCodigo);

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(mailFrom);
        helper.setTo(emailDestino);
        helper.setSubject("Código de verificación - Sabore");
        helper.setText(htmlCodigoVerificacion(nuevoCodigo.getCodigo()), true);

        mailSender.send(message);
    }

    public void enviarComprobanteCompra(String emailDestino, byte[] comprobante) throws MessagingException{

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8") ;
        helper.setFrom(mailFrom);
        helper.setTo(emailDestino);
        helper.setSubject("Tu comprobante - Sabore");
        helper.setText("Adjuntamos el e-ticket de tu compra.", true);
        helper.addAttachment("eticket-sabore.pdf", new ByteArrayResource(comprobante));
        mailSender.send(message);
    }

    // ── Helpers privados ──────────────────────────────────────

    private void sendResolucionSafely(String emailDestino, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(emailDestino);
        message.setSubject(subject);
        message.setText(text);
        sendSafely(message, emailDestino);
    }

    private void sendSafely(SimpleMailMessage message, String destino) {
        try {
            mailSender.send(message);
        } catch (Exception ex) {
            log.warn("No se pudo enviar el correo a {}: {}", destino, ex.getMessage());
        }
    }

    private String htmlCodigoVerificacion(String codigo) {
          return "<div style='background:#f4f4f4;padding:2rem 1rem;font-family:Arial,sans-serif;'>" +
                "<div style='max-width:480px;margin:0 auto;background:#fff;border-radius:12px;overflow:hidden;border:1px solid #ddd;'>" +
                "<div style='background:#1a5c3a;padding:2rem 1.5rem;text-align:center;'>" +
                "<img src='' alt='Sabore' style='width:80px;height:80px;border-radius:50%;object-fit:contain;'/>" +
                "<h1 style='color:#fff;font-size:22px;letter-spacing:2px;margin:0.75rem 0 0;'>SABORE</h1></div>" +
                "<div style='padding:2rem 1.5rem;'>" +
                "<h2 style='color:#1a5c3a;font-size:18px;'>Código de activación</h2>" +
                "<p style='color:#444;font-size:14px;line-height:1.6;'>Usá el siguiente código para activar tu cuenta:</p>" +
                "<div style='background:#e8f5ee;border:1.5px dashed #1D9E75;border-radius:8px;text-align:center;padding:1rem;margin:1.5rem 0;'>" +
                "<span style='font-size:28px;font-weight:700;letter-spacing:8px;color:#0F6E56;font-family:monospace;'>" + codigo + "</span>" +
                "<p style='font-size:12px;color:#888;margin:6px 0 0;'>Este código expira en 15 minutos</p></div>" +
                "<div style='background:#f9f9f9;border-top:1px solid #e0e0e0;padding:1rem 1.5rem;text-align:center;'>" +
                "<p style='font-size:12px;color:#888;margin:0;'>© 2026 Sabore · Correo automático, no responder.</p></div>" +
                "</div></div>";
    }
}
