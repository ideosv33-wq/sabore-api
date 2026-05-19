/*
 * Excepción de dominio: el local no está habilitado para operar en el sistema.
 */
package com.sabore.exception;

public class LocalNoHabilitadoException extends RuntimeException {

	public LocalNoHabilitadoException(String message) {
		super(message);
	}
}
