/*
 * Excepción de dominio: imágenes de solicitud inválidas (cantidad o formato).
 */
package com.sabore.solicitudes.errors;

public class ImagenesSolicitudInvalidaException extends RuntimeException {

	public ImagenesSolicitudInvalidaException(String message) {
		super(message);
	}
}
