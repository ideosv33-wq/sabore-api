/*
 * Excepción de dominio: el email ya está registrado en el sistema.
 */
package com.sabore.exception;

public class EmailYaExisteException extends RuntimeException {

	public EmailYaExisteException(String message) {
		super(message);
	}
}
