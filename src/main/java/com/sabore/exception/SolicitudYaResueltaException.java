/*
 * Excepción de dominio: la solicitud ya fue aprobada o rechazada.
 */
package com.sabore.exception;

public class SolicitudYaResueltaException extends RuntimeException {

	public SolicitudYaResueltaException(String message) {
		super(message);
	}
}
