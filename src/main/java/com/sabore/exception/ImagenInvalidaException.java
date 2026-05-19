/*
 * Excepción de dominio: archivo de imagen no cumple tipo o tamaño permitido.
 */
package com.sabore.exception;

public class ImagenInvalidaException extends RuntimeException {

	public ImagenInvalidaException(String message) {
		super(message);
	}
}
