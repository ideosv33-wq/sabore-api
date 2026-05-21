/*
 * Excepción de dominio: no existe un plato con el identificador indicado para el local.
 */
package com.sabore.exception;

public class PlatoNotFoundException extends RuntimeException {

	public PlatoNotFoundException(String message) {
		super(message);
	}
}
