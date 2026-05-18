/*
 * Adaptador stub: registra en log el envío de contraseña temporal (sustituir por SMTP en producción).
 */
package com.sabore.solicitudes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingNotificacionContrasenaAdapter implements NotificacionContrasenaPort {

	private static final Logger log = LoggerFactory.getLogger(LoggingNotificacionContrasenaAdapter.class);

	@Override
	public void enviarContrasenaTemporal(String email, String contrasenaTemporal) {
		log.info(
				"[STUB email] Contraseña temporal para local {} — sustituir por envío SMTP real",
				email);
		log.debug("[STUB email] Contraseña temporal (solo dev): {}", contrasenaTemporal);
	}
}
