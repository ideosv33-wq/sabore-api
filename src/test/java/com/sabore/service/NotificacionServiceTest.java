/*
 * Tests unitarios de NotificacionService (remitente y contenido de correos).
 */
package com.sabore.service;

import static org.mockito.Mockito.verify;

import com.sabore.usuario.NotificacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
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
	void notifyResolucionSolicitud_whenAprobado_sendsFromConfiguredUsername() {
		notificacionService.notifyResolucionSolicitud("local@example.com", EstadoSolicitud.APROBADO);

		SimpleMailMessage message = captureSentMessage();
		org.assertj.core.api.Assertions.assertThat(message.getFrom()).isEqualTo(MAIL_FROM);
		org.assertj.core.api.Assertions.assertThat(message.getTo()).containsExactly("local@example.com");
		org.assertj.core.api.Assertions.assertThat(message.getSubject()).contains("aprobado");
	}

	@Test
	void notifyResolucionSolicitud_whenRechazado_sendsRejectionSubject() {
		notificacionService.notifyResolucionSolicitud("local@example.com", EstadoSolicitud.RECHAZADO);

		SimpleMailMessage message = captureSentMessage();
		org.assertj.core.api.Assertions.assertThat(message.getFrom()).isEqualTo(MAIL_FROM);
		org.assertj.core.api.Assertions.assertThat(message.getSubject()).contains("Resolución");
	}

	private SimpleMailMessage captureSentMessage() {
		ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender).send(captor.capture());
		return captor.getValue();
	}
}
