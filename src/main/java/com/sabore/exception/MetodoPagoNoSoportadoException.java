/*
 * Excepción de dominio: el método de pago elegido no está entre los aceptados por el local.
 */
package com.sabore.exception;

public class MetodoPagoNoSoportadoException extends RuntimeException {

	public MetodoPagoNoSoportadoException(String message) {
		super(message);
	}
}
