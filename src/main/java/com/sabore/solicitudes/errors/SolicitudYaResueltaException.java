/*
 * Excepción de dominio: la solicitud ya fue aprobada o rechazada.
 */
package com.sabore.solicitudes.errors;

public class SolicitudYaResueltaException extends RuntimeException {

	public SolicitudYaResueltaException(String message) {
		super(message);
	}
}
