/*
 * Envío de notificaciones por correo a locales (solicitud y resolución administrativa).
 */
package com.sabore.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.sabore.model.enums.EstadoSolicitud;

@Service
public class NotificacionService {

	private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);

	private final JavaMailSender mailSender;
	private final String mailFrom;

	public NotificacionService(
			JavaMailSender mailSender,
			@Value("${spring.mail.username}") String mailFrom) {
		this.mailSender = mailSender;
		this.mailFrom = mailFrom;
	}

	public void notifyCreacionSolicitud(String email) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setTo(email);
		message.setSubject("Tu solicitud de habilitación está en revisión - Sabore");
		message.setText("Hola,\n\nGracias por registrarte en Sabore. Hemos recibido tu solicitud de habilitación de local correctamente.\n\nNuestro equipo está revisando tu información y te notificaremos a la brevedad una vez que tu local sea aprobado.\n\nMientras tanto, si tenés alguna consulta podés responder a este correo.\n\n¡Bienvenido a Sabore!\n\nEl equipo de Sabore");

		try {
			mailSender.send(message);
		}
		catch (Exception ex) {
			log.warn("No se pudo enviar el correo de creación de solicitud a {}: {}", email, ex.getMessage());
		}
	}

	public void notifyResolucionSolicitud(String emailDestino, EstadoSolicitud resolucion) {
		if (resolucion == EstadoSolicitud.APROBADO) {
			sendResolucionSafely(
					emailDestino,
					"Tu local fue aprobado - Sabore",
					"""
							Hola,

							Tu solicitud de habilitación fue aprobada. Tu local ya puede operar en la plataforma Sabore.

							Iniciá sesión con tu cuenta para configurar tu menú y la disponibilidad de tu comercio.

							¡Bienvenido a Sabore!

							El equipo de Sabore
							""");
			return;
		}
		if (resolucion == EstadoSolicitud.RECHAZADO) {
			sendResolucionSafely(
					emailDestino,
					"Resolución de tu solicitud de habilitación - Sabore",
					"""
							Hola,

							Lamentamos informarte que tu solicitud de habilitación de local no fue aprobada en esta ocasión.

							Si tenés consultas sobre esta resolución podés responder a este correo.

							El equipo de Sabore
							""");
		}
	}

	private void sendResolucionSafely(String emailDestino, String subject, String text) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(mailFrom);
		message.setTo(emailDestino);
		message.setSubject(subject);
		message.setText(text);
		try {
			mailSender.send(message);
		}
		catch (Exception ex) {
			log.warn("No se pudo enviar el correo de resolución a {}: {}", emailDestino, ex.getMessage());
		}
	}
}
