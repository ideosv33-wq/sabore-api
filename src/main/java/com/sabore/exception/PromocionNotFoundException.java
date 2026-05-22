/*
 * Excepción de dominio: no existe la promoción o no pertenece al local indicado.
 */
package com.sabore.exception;

public class PromocionNotFoundException extends RuntimeException {

	public PromocionNotFoundException(String message) {
		super(message);
	}
}
