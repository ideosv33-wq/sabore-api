/*
 * Excepción de dominio del módulo autenticación por usuario o contraseña incorrectos.
 * Se traduce a HTTP 401 en GlobalExceptionHandler.
 */
package com.sabore.exception;

public class InvalidCredentialsException extends RuntimeException {

	public InvalidCredentialsException(String message) {
		super(message);
	}
}
