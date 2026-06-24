/*
 * Excepción de dominio: parámetro mes con formato inválido (se espera yyyy-MM).
 */
package com.sabore.exception;

public class MesInvalidoException extends RuntimeException {

	public MesInvalidoException(String message) {
		super(message);
	}
}
