/*
 * Puerto de notificación: envío de contraseña temporal al alta de un local.
 */
package com.sabore.service;

public interface NotificacionContrasenaPort {

	void enviarContrasenaTemporal(String email, String contrasenaTemporal);
}
