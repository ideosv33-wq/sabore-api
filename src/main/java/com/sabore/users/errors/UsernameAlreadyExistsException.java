/*
 * Excepción de dominio del módulo usuarios cuando el username ya está registrado.
 * Se traduce a HTTP 409 en GlobalExceptionHandler.
 */
package com.sabore.users.errors;

public class UsernameAlreadyExistsException extends RuntimeException {

	public UsernameAlreadyExistsException(String message) {
		super(message);
	}
}
