/*
 * Excepción de dominio: el local ya tiene un plato con ese nombre en su menú.
 */
package com.sabore.exception;

public class PlatoNombreDuplicadoException extends RuntimeException {

	public PlatoNombreDuplicadoException(String message) {
		super(message);
	}
}
