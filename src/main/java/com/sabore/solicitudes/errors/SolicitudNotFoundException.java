/*
 * Excepción de dominio: solicitud de local no encontrada.
 */
package com.sabore.solicitudes.errors;

public class SolicitudNotFoundException extends RuntimeException {

	public SolicitudNotFoundException(String message) {
		super(message);
	}
}
