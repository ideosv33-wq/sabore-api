/*
 * Excepción de dominio: el email ya está registrado en el sistema.
 */
package com.sabore.usuarios.errors;

public class EmailYaExisteException extends RuntimeException {

	public EmailYaExisteException(String message) {
		super(message);
	}
}
