/*
 * Excepción de dominio del módulo usuarios cuando el username ya está registrado.
 * Se traduce a HTTP 409 en GlobalExceptionHandler.
 */
package com.sabore.usuarios.errors;

public class NombreUsuarioYaExisteException extends RuntimeException {

	public NombreUsuarioYaExisteException(String message) {
		super(message);
	}
}
