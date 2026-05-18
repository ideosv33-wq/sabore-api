/*
 * Excepción de autenticación: la cuenta existe pero está bloqueada.
 */
package com.sabore.auth.errors;

public class UsuarioBloqueadoException extends RuntimeException {

	public UsuarioBloqueadoException(String message) {
		super(message);
	}
}
