/*
 * Excepción de autenticación: la cuenta existe pero está bloqueada.
 */
package com.sabore.exception;

public class UsuarioBloqueadoException extends RuntimeException {

	public UsuarioBloqueadoException(String message) {
		super(message);
	}
}
