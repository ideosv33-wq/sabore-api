/*
  Servicio de aplicación del módulo notificación.
 */

package com.sabore.usuario;

import com.sabore.exception.UsuarioNoVerificadoException;
import com.sabore.usuario.cliente.Cliente;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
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
        String cuerpo = parrafo("Gracias por registrarte en Sabore. Tu solicitud de habilitación está siendo "
                + "revisada por nuestro equipo.")
                + parrafo("Te avisaremos por este medio en cuanto tengamos una resolución.");
        sendHtmlSafely(email, "Tu solicitud de habilitación está en revisión - Sabore",
                htmlPlantilla("Solicitud en revisión", cuerpo));
    }

    public void notifyNuevoPedido(String emailLocal, Long pedidoId) {
        String cuerpo = parrafo("Recibiste un nuevo pedido (#" + pedidoId + ") con el pago confirmado.")
                + parrafo("Ingresá a Sabore para gestionarlo.");
        sendHtmlSafely(emailLocal, "Nuevo pedido recibido - Sabore",
                htmlPlantilla("Nuevo pedido recibido", cuerpo));
    }

    public void notifyPedidoCanceladoLocal(String emailLocal, Long pedidoId, String emailCliente) {
        String cuerpo = parrafo("El pedido #" + pedidoId + " fue cancelado por el cliente.")
                + parrafo("Podés contactar al cliente al correo: " + emailCliente + ".");
        sendHtmlSafely(emailLocal, "Pedido cancelado - Sabore",
                htmlPlantilla("Pedido cancelado", cuerpo));
    }

    public void notifyNuevoReclamoLocal(String emailLocal, Long pedidoId) {
        String cuerpo = parrafo("Un cliente ingresó un reclamo sobre el pedido (#" + pedidoId + ").")
                + parrafo("Ingresá a Sabore para revisarlo y responderlo.");
        sendHtmlSafely(emailLocal, "Nuevo reclamo recibido - Sabore",
                htmlPlantilla("Nuevo reclamo recibido", cuerpo));
    }

    public void notifyResolucionSolicitud(String emailDestino, EstadoSolicitud resolucion) {
        if (resolucion == EstadoSolicitud.APROBADO) {
            String cuerpo = parrafo("Tu solicitud fue aprobada. Ya podés ingresar a Sabore y comenzar a operar "
                    + "con tu local.");
            sendHtmlSafely(emailDestino, "Tu local fue aprobado - Sabore",
                    htmlPlantilla("Tu local fue aprobado", cuerpo));
        } else if (resolucion == EstadoSolicitud.RECHAZADO) {
            String cuerpo = parrafo("Lamentamos informarte que tu solicitud no fue aprobada.")
                    + parrafo("Si considerás que esto es un error, comunicate con soporte.");
            sendHtmlSafely(emailDestino, "Resolución de tu solicitud - Sabore",
                    htmlPlantilla("Resolución de tu solicitud", cuerpo));
        }
    }

    // ── Clientes ─────────────────────────────────────────────

    @Transactional
    public void enviarMailVerificacion(String emailDestino) {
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

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailFrom);
            helper.setTo(emailDestino);
            helper.setSubject("Código de verificación - Sabore");
            helper.setText(htmlCodigoVerificacion(nuevoCodigo.getCodigo()), true);

            mailSender.send(message);
        } catch (RuntimeException | MessagingException e) {
            throw new RuntimeException(e);
        }
    }

    /* este caso de uso usa el mismo codigo de verificacion del correo*/
    /* uso el mismo codigo de verificacion*/
    @Transactional
    public void enviarMailRecuperacion(String emailDestino) throws MessagingException {

        Usuario user = usuarioRepository.findByEmail(emailDestino)
                .orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado"));

        if (!(user instanceof Cliente cliente)) {
            throw new IllegalArgumentException("Cliente no encontrado: " + emailDestino);
        }
        if (!cliente.isVerificado()) {
            throw new UsuarioNoVerificadoException("El usuario no esta verificado");
        }

        CodigoVerificacion nuevoCodigo = new CodigoVerificacion();
        nuevoCodigo.setUsuario(user);
        codigoActivacionRepository.save(nuevoCodigo);

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(mailFrom);
        helper.setTo(emailDestino);
        helper.setSubject("Código de recuperación - Sabore");
        helper.setText(htmlPassRecover(nuevoCodigo.getCodigo()), true);

        mailSender.send(message);
    }

    @Async
    public void enviarComprobanteCompra(String emailDestino, byte[] comprobante, Long idPedido, Long demora) throws MessagingException {

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setFrom(mailFrom);
        helper.setTo(emailDestino);
        helper.setSubject("Tu comprobante - Sabore");
        helper.setText(htmlPedidoConfirmadoConComprobante(idPedido, demora), true);
        helper.addAttachment("eticket-sabore.pdf", new ByteArrayResource(comprobante));
        mailSender.send(message);
    }
    // ── Administrador ─────────────────────────────────────────

    public void notifyClienteBloqueado(String email, boolean tienePedidosActivos) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailFrom);
            helper.setTo(email);
            helper.setSubject("Tu cuenta ha sido suspendida - Sabore");
            helper.setText(htmlClienteBloqueado(tienePedidosActivos), true);
            mailSender.send(message);
        } catch (Exception ex) {
            log.warn("No se pudo enviar el correo a {}: {}", email, ex.getMessage());
        }
    }

    public void notifyLocalBloqueado(String email) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailFrom);
            helper.setTo(email);
            helper.setSubject("Tu local ha sido suspendido - Sabore");
            helper.setText(htmlLocalBloqueado(), true);
            mailSender.send(message);
        } catch (Exception ex) {
            log.warn("No se pudo enviar el correo a {}: {}", email, ex.getMessage());
        }
    }

    public void notifyReclamoProcesado(String email) {
        try{
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailFrom);
            helper.setTo(email);
            helper.setSubject("Tu reclamo ha sido atendido y se ha añadido un cupón a tu billetera online - Sabore");
            helper.setText(htmlReclamo(), true);
            mailSender.send(message);
        } catch (Exception ex) {
            log.warn("No se pudo enviar el correo a {}: {}", email, ex.getMessage());
        }

    }

    public void notifyClientePedidosCanceladosPorLocal(String email, float montoReintegrado) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailFrom);
            helper.setTo(email);
            helper.setSubject("Tus pedidos fueron cancelados - Sabore");
            helper.setText(htmlPedidosCanceladosPorLocal(montoReintegrado), true);
            mailSender.send(message);
        } catch (Exception ex) {
            log.warn("No se pudo enviar el correo a {}: {}", email, ex.getMessage());
        }
    }


    // ── Helpers privados ──────────────────────────────────────

    /* Envía un correo HTML con manejo seguro de errores (loguea sin propagar). */
    private void sendHtmlSafely(String emailDestino, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailFrom);
            helper.setTo(emailDestino);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
        } catch (Exception ex) {
            log.warn("No se pudo enviar el correo a {}: {}", emailDestino, ex.getMessage());
        }
    }

    /* Párrafo de cuerpo con el estilo estándar de la plantilla Sabore. */
    private String parrafo(String texto) {
        return "<p style='color:#444;font-size:14px;line-height:1.6;'>" + texto + "</p>";
    }

    /* Plantilla base Sabore: cabecera de marca, título, cuerpo HTML y pie. */
    private String htmlPlantilla(String titulo, String cuerpoHtml) {
        return "<div style='background:#f4f4f4;padding:2rem 1rem;font-family:Arial,sans-serif;'>"
                + "<div style='max-width:480px;margin:0 auto;background:#fff;border-radius:12px;overflow:hidden;border:1px solid #ddd;'>"
                + "<div style='background:#1a5c3a;padding:2rem 1.5rem;text-align:center;'>"
                + "<h1 style='color:#fff;font-size:22px;letter-spacing:2px;margin:0;'>SABORE</h1></div>"
                + "<div style='padding:2rem 1.5rem;'>"
                + "<h2 style='color:#1a5c3a;font-size:18px;'>" + titulo + "</h2>"
                + cuerpoHtml
                + "</div>"
                + "<div style='background:#f9f9f9;border-top:1px solid #e0e0e0;padding:1rem 1.5rem;text-align:center;'>"
                + "<p style='font-size:12px;color:#888;margin:0;'>© 2026 Sabore · Correo automático, no responder.</p></div>"
                + "</div></div>";
    }

    private String htmlLocalBloqueado() {
        return "<div style='background:#f4f4f4;padding:2rem 1rem;font-family:Arial,sans-serif;'>"
                + "<div style='max-width:480px;margin:0 auto;background:#fff;border-radius:12px;overflow:hidden;border:1px solid #ddd;'>"
                + "<div style='background:#1a5c3a;padding:2rem 1.5rem;text-align:center;'>"
                + "<h1 style='color:#fff;font-size:22px;letter-spacing:2px;margin:0;'>SABORE</h1></div>"
                + "<div style='padding:2rem 1.5rem;'>"
                + "<h2 style='color:#c0392b;font-size:18px;'>Local suspendido</h2>"
                + "<p style='color:#444;font-size:14px;line-height:1.6;'>Tu local ha sido suspendido por nuestro equipo de administración. "
                + "Durante la suspensión no podrás recibir nuevos pedidos.</p>"
                + "<p style='color:#444;font-size:14px;line-height:1.6;'>Si considerás que esto es un error, comunicate con soporte.</p>"
                + "</div>"
                + "<div style='background:#f9f9f9;border-top:1px solid #e0e0e0;padding:1rem 1.5rem;text-align:center;'>"
                + "<p style='font-size:12px;color:#888;margin:0;'>© 2026 Sabore · Correo automático, no responder.</p></div>"
                + "</div></div>";
    }

    private String htmlClienteBloqueado(boolean tienePedidosActivos) {
        String pedidosParrafo = tienePedidosActivos
                ? "<p style='color:#444;font-size:14px;line-height:1.6;'>Tenías pedidos en curso al momento de la suspensión. "
                  + "Por favor comunicate con nuestro equipo de soporte para gestionar el reintegro del dinero.</p>"
                : "";
        return "<div style='background:#f4f4f4;padding:2rem 1rem;font-family:Arial,sans-serif;'>"
                + "<div style='max-width:480px;margin:0 auto;background:#fff;border-radius:12px;overflow:hidden;border:1px solid #ddd;'>"
                + "<div style='background:#1a5c3a;padding:2rem 1.5rem;text-align:center;'>"
                + "<h1 style='color:#fff;font-size:22px;letter-spacing:2px;margin:0;'>SABORE</h1></div>"
                + "<div style='padding:2rem 1.5rem;'>"
                + "<h2 style='color:#c0392b;font-size:18px;'>Cuenta suspendida</h2>"
                + "<p style='color:#444;font-size:14px;line-height:1.6;'>Tu cuenta ha sido suspendida por nuestro equipo de administración. "
                + "Si considerás que esto es un error, comunicate con soporte.</p>"
                + pedidosParrafo
                + "</div>"
                + "<div style='background:#f9f9f9;border-top:1px solid #e0e0e0;padding:1rem 1.5rem;text-align:center;'>"
                + "<p style='font-size:12px;color:#888;margin:0;'>© 2026 Sabore · Correo automático, no responder.</p></div>"
                + "</div></div>";
    }

    private String htmlPedidosCanceladosPorLocal(float montoReintegrado) {
        String monto = String.format("%.2f", montoReintegrado);
        return "<div style='background:#f4f4f4;padding:2rem 1rem;font-family:Arial,sans-serif;'>"
                + "<div style='max-width:480px;margin:0 auto;background:#fff;border-radius:12px;overflow:hidden;border:1px solid #ddd;'>"
                + "<div style='background:#1a5c3a;padding:2rem 1.5rem;text-align:center;'>"
                + "<h1 style='color:#fff;font-size:22px;letter-spacing:2px;margin:0;'>SABORE</h1></div>"
                + "<div style='padding:2rem 1.5rem;'>"
                + "<h2 style='color:#e67e22;font-size:18px;'>Pedidos cancelados</h2>"
                + "<p style='color:#444;font-size:14px;line-height:1.6;'>Lamentamos informarte que tus pedidos fueron cancelados "
                + "debido a problemas con el local. Disculpá los inconvenientes.</p>"
                + "<div style='background:#e8f5ee;border:1.5px dashed #1D9E75;border-radius:8px;text-align:center;padding:1rem;margin:1.5rem 0;'>"
                + "<p style='font-size:14px;color:#444;margin:0 0 4px;'>Monto acreditado en tus cupones</p>"
                + "<span style='font-size:28px;font-weight:700;color:#0F6E56;'>$ " + monto + "</span></div>"
                + "<p style='color:#444;font-size:14px;line-height:1.6;'>El crédito ya está disponible en tu cuenta para usarlo en tu próximo pedido.</p>"
                + "</div>"
                + "<div style='background:#f9f9f9;border-top:1px solid #e0e0e0;padding:1rem 1.5rem;text-align:center;'>"
                + "<p style='font-size:12px;color:#888;margin:0;'>© 2026 Sabore · Correo automático, no responder.</p></div>"
                + "</div></div>";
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

    private String htmlPassRecover(String codigo) {
        return "<div style='background:#f4f4f4;padding:2rem 1rem;font-family:Arial,sans-serif;'>" +
                "<div style='max-width:480px;margin:0 auto;background:#fff;border-radius:12px;overflow:hidden;border:1px solid #ddd;'>" +
                "<div style='background:#1a5c3a;padding:2rem 1.5rem;text-align:center;'>" +
                "<img src='' alt='Sabore' style='width:80px;height:80px;border-radius:50%;object-fit:contain;'/>" +
                "<h1 style='color:#fff;font-size:22px;letter-spacing:2px;margin:0.75rem 0 0;'>SABORE</h1></div>" +
                "<div style='padding:2rem 1.5rem;'>" +
                "<h2 style='color:#1a5c3a;font-size:18px;'>Código de recuperación</h2>" +
                "<p style='color:#444;font-size:14px;line-height:1.6;'>Usa el siguiente código para recuper tu contraseña:</p>" +
                "<div style='background:#e8f5ee;border:1.5px dashed #1D9E75;border-radius:8px;text-align:center;padding:1rem;margin:1.5rem 0;'>" +
                "<span style='font-size:28px;font-weight:700;letter-spacing:8px;color:#0F6E56;font-family:monospace;'>" + codigo + "</span>" +
                "<p style='font-size:12px;color:#888;margin:6px 0 0;'>Este código expira en 15 minutos</p></div>" +
                "<div style='background:#f9f9f9;border-top:1px solid #e0e0e0;padding:1rem 1.5rem;text-align:center;'>" +
                "<p style='font-size:12px;color:#888;margin:0;'>© 2026 Sabore · Correo automático, no responder.</p></div>" +
                "</div></div>";
    }

    private String htmlReclamo() {
        return "<div style='background:#f4f4f4;padding:2rem 1rem;font-family:Arial,sans-serif;'>" +
                "<div style='max-width:480px;margin:0 auto;background:#fff;border-radius:12px;overflow:hidden;border:1px solid #ddd;'>" +
                "<div style='background:#1a5c3a;padding:2rem 1.5rem;text-align:center;'>" +
                "<h1 style='color:#fff;font-size:22px;letter-spacing:2px;margin:0;'>SABORE</h1></div>" +
                "<div style='padding:2rem 1.5rem;'>" +
                "<h2 style='color:#1a5c3a;font-size:18px;'>Tu reclamo ha sido atendido</h2>" +
                "<p style='color:#444;font-size:14px;line-height:1.6;'>Revisamos tu reclamo y ya fue atendido por el local. " +
                "Como compensación, acreditamos un cupón en tu billetera online de Sabore.</p>" +
                "<p style='color:#444;font-size:14px;line-height:1.6;'>Podés usar ese saldo en tu próximo pedido. " +
                "Consultá el detalle en tu ventana de reclamos.</p>" +
                "</div>" +
                "<div style='background:#f9f9f9;border-top:1px solid #e0e0e0;padding:1rem 1.5rem;text-align:center;'>" +
                "<p style='font-size:12px;color:#888;margin:0;'>© 2026 Sabore · Correo automático, no responder.</p></div>" +
                "</div></div>";
    }




    private String htmlPedidoConfirmadoConComprobante(Long idPedido, Long tiempoEstimado) {
        return "<div style='background:#f4f4f4;padding:2rem 1rem;font-family:Arial,sans-serif;'> "
                + "<div style='max-width:480px;margin:0 auto;background:#fff;border-radius:12px;overflow:hidden;border:1px solid #ddd;'>"
                + ""
                + "<div style='background:#1a5c3a;padding:2rem 1.5rem;text-align:center;'>"
                + "<h1 style='color:#fff;font-size:22px;letter-spacing:2px;margin:0;'>SABORE</h1></div>"
                + ""
                + "<div style='padding:2rem 1.5rem;'>"
                + "<h2 style='color:#1a5c3a;font-size:20px;margin-top:0;'>¡Tu pedido está en preparación!</h2>"
                + "<p style='color:#444;font-size:14px;line-height:1.6;'>¡Hola! El local ya aceptó tu orden y está preparando tu pedido. "
                + ""
                + "<div style='background:#e8f5ee;border:1.5px dashed #1D9E75;border-radius:8px;text-align:center;padding:1.5rem;margin:1.5rem 0;'>"
                + "<p style='font-size:12px;color:#666;text-transform:uppercase;letter-spacing:1px;margin:0 0 5px;'>Pedido N° " + idPedido + "</p>"
                + "<p style='font-size:14px;color:#444;margin:0 0 4px;'>Tiempo estimado de llegada</p>"
                + "<span style='font-size:28px;font-weight:700;color:#0F6E56;'>" + tiempoEstimado + " min</span></div>"
                + "<p style='color:#444;font-size:14px;line-height:1.6;'>Adjunto a este correo vas a encontrar el comprobante de compra.</p>"
                + "<p style='color:#444;font-size:14px;line-height:1.6;margin-bottom:0;'>¡Que disfrutes tu comida!</p>"
                + "</div>"
                + ""
                + "<div style='background:#f9f9f9;border-top:1px solid #e0e0e0;padding:1rem 1.5rem;text-align:center;'>"
                + "<p style='font-size:12px;color:#888;margin:0;'>© 2026 Sabore · Correo automático, no responder.</p></div>"
                + "</div></div>";
    }

    private String htmlPedidoRechazadoConReembolso(Long idPedido) {
        return "<div style='background:#f4f4f4;padding:2rem 1rem;font-family:Arial,sans-serif;'> "
                + "<div style='max-width:480px;margin:0 auto;background:#fff;border-radius:12px;overflow:hidden;border:1px solid #ddd;'>"
                + ""
                + "<div style='background:#bc3b3b;padding:2rem 1.5rem;text-align:center;'>" // 💡 Rojo sutil para alertas
                + "<h1 style='color:#fff;font-size:22px;letter-spacing:2px;margin:0;'>SABORE</h1></div>"
                + ""
                + "<div style='padding:2rem 1.5rem;'>"
                + "<h2 style='color:#bc3b3b;font-size:20px;margin-top:0;'>Tu pedido no pudo ser aceptado</h2>"
                + "<p style='color:#444;font-size:14px;line-height:1.6;'>¡Hola! Lamentamos informarte que el local no pudo procesar tu orden en este momento y el pedido tuvo que ser cancelado.</p>"
                + ""
                + "<div style='background:#fdf2f2;border:1.5px dashed #e53e3e;border-radius:8px;text-align:center;padding:1.5rem;margin:1.5rem 0;'>"
                + "<p style='font-size:12px;color:#666;text-transform:uppercase;letter-spacing:1px;margin:0 0 5px;'>Pedido N° " + idPedido + "</p>"
                + "<p style='font-size:14px;color:#444;margin:0 0 4px;'>Estado del pago</p>"
                + "<span style='font-size:22px;font-weight:700;color:#c53030;'>Dinero Reembolsado</span></div>"
                + ""
                + "<p style='color:#444;font-size:14px;line-height:1.6;'><strong>¡No te preocupes por tu dinero!</strong> El importe total abonado ya fue acreditado de forma inmediata en la **billetera virtual** de tu cuenta en la aplicación.</p>"
                + "<p style='color:#444;font-size:14px;line-height:1.6;'>Vas a poder usar este saldo disponible para cualquier otra compra que realices en Sabore.</p>"
                + "<p style='color:#444;font-size:14px;line-height:1.6;margin-bottom:0;'>Te pedimos disculpas por los inconvenientes ocasionados.</p>"
                + "</div>"
                + ""
                + "<div style='background:#f9f9f9;border-top:1px solid #e0e0e0;padding:1rem 1.5rem;text-align:center;'>"
                + "<p style='font-size:12px;color:#888;margin:0;'>© 2026 Sabore · Correo automático, no responder.</p></div>"
                + "</div></div>";
    }


}
