/*
 * Excepción de dominio: rango de fechas inválido en una promoción (fecha fin anterior a fecha inicio).
 */
package com.sabore.exception;

public class PromocionFechasInvalidasException extends RuntimeException {

	public PromocionFechasInvalidasException(String message) {
		super(message);
	}
}
