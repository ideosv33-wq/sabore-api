/*
 * Excepción de dominio: ya existe una categoría con ese nombre (case-insensitive).
 */
package com.sabore.exception;

public class CategoriaNombreDuplicadoException extends RuntimeException {

	public CategoriaNombreDuplicadoException(String message) {
		super(message);
	}
}
