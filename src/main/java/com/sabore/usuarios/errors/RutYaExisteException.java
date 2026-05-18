/*
 * Excepción de dominio: RUT de local ya registrado.
 */
package com.sabore.usuarios.errors;

public class RutYaExisteException extends RuntimeException {

	public RutYaExisteException(String message) {
		super(message);
	}
}
