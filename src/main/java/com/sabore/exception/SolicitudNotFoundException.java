/*
 * Excepción de dominio: solicitud de local no encontrada.
 */
package com.sabore.exception;

public class SolicitudNotFoundException extends RuntimeException {

	public SolicitudNotFoundException(String message) {
		super(message);
	}
}
