/*
 * Excepción de dominio: el plato existe pero no está disponible para ser pedido.
 */
package com.sabore.exception;

public class PlatoNoDisponibleException extends RuntimeException {

	public PlatoNoDisponibleException(String message) {
		super(message);
	}
}
