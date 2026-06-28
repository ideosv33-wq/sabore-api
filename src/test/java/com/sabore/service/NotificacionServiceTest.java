/*
 * Tests unitarios de NotificacionService (remitente y contenido de correos).
 */
package com.sabore.service;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Properties;

import com.sabore.usuario.NotificacionService;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import com.sabore.usuario.UsuarioRepository;
import com.sabore.usuario.CodigoActivacionRepository;

import com.sabore.enums.EstadoSolicitud;

@ExtendWith(MockitoExtension.class)
class NotificacionServiceTest {

	private static final String MAIL_FROM = "noreply@sabore.com";

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private CodigoActivacionRepository codigoActivacionRepository;

	@Mock
	private JavaMailSender mailSender;

	private NotificacionService notificacionService;

	@BeforeEach
	void setUp() {
		notificacionService = new NotificacionService(mailSender, usuarioRepository, codigoActivacionRepository, MAIL_FROM);
	}

	@Test
	void notifyResolucionSolicitud_whenAprobado_sendsFromConfiguredUsername() throws Exception {
		MimeMessage mime = freshMime();
		when(mailSender.createMimeMessage()).thenReturn(mime);

		notificacionService.notifyResolucionSolicitud("local@example.com", EstadoSolicitud.APROBADO);

		verify(mailSender).send(mime);
		org.assertj.core.api.Assertions.assertThat(mime.getFrom()[0].toString()).isEqualTo(MAIL_FROM);
		org.assertj.core.api.Assertions.assertThat(mime.getAllRecipients()[0].toString()).isEqualTo("local@example.com");
		org.assertj.core.api.Assertions.assertThat(mime.getSubject()).contains("aprobado");
	}

	@Test
	void notifyResolucionSolicitud_whenRechazado_sendsRejectionSubject() throws Exception {
		MimeMessage mime = freshMime();
		when(mailSender.createMimeMessage()).thenReturn(mime);

		notificacionService.notifyResolucionSolicitud("local@example.com", EstadoSolicitud.RECHAZADO);

		verify(mailSender).send(mime);
		org.assertj.core.api.Assertions.assertThat(mime.getFrom()[0].toString()).isEqualTo(MAIL_FROM);
		org.assertj.core.api.Assertions.assertThat(mime.getSubject()).contains("Resolución");
	}

	private MimeMessage freshMime() {
		return new MimeMessage(Session.getInstance(new Properties()));
	}
}
