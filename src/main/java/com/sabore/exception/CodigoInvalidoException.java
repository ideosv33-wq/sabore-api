/*
 * Excepción de dominio: no existe una categoría con el identificador indicado o la lista es inválida.
 */
package com.sabore.exception;

public class CodigoInvalidoException extends RuntimeException {

	public CodigoInvalidoException(String message) {
		super(message);
	}
}
