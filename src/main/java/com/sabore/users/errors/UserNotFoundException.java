/*
 * Excepción de dominio del módulo usuarios cuando no existe el usuario solicitado.
 * Se traduce a HTTP 404 en GlobalExceptionHandler.
 */
package com.sabore.users.errors;

public class UserNotFoundException extends RuntimeException {

	public UserNotFoundException(String message) {
		super(message);
	}
}
