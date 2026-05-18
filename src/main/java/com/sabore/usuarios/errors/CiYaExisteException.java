/*
 * Excepción de dominio: la cédula ya está registrada en el sistema.
 */
package com.sabore.usuarios.errors;

public class CiYaExisteException extends RuntimeException {

	public CiYaExisteException(String message) {
		super(message);
	}
}
