/*
 * Excepción de dominio: no existe una categoría con el identificador indicado o la lista es inválida.
 */
package com.sabore.exception;

public class CategoriaNotFoundException extends RuntimeException {

	public CategoriaNotFoundException(String message) {
		super(message);
	}
}
