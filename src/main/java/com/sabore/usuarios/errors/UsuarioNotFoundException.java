/*
 * Excepción de dominio del módulo usuarios cuando no existe el usuario solicitado.
 * Se traduce a HTTP 404 en GlobalExceptionHandler.
 */
package com.sabore.usuarios.errors;

public class UsuarioNotFoundException extends RuntimeException {

	public UsuarioNotFoundException(String message) {
		super(message);
	}
}
