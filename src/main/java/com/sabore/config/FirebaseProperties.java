/*
 * Propiedades de Firebase (prefijo app.firebase) para el Admin SDK / notificaciones push FCM.
 * enabled: si false, no se inicializa Firebase (dev/test sin credencial). credentialsPath:
 * ruta en disco al JSON de la cuenta de servicio; si vacío, se busca en el classpath.
 */
package com.sabore.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.firebase")
public class FirebaseProperties {

	private boolean enabled = true;

	private String credentialsPath;

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public String getCredentialsPath() {
		return credentialsPath;
	}

	public void setCredentialsPath(String credentialsPath) {
		this.credentialsPath = credentialsPath;
	}
}
