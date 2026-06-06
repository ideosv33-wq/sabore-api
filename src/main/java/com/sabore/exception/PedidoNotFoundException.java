/*
 * Excepción de dominio: no existe un pedido con el identificador indicado para el cliente.
 */
package com.sabore.exception;

public class PedidoNotFoundException extends RuntimeException {

	public PedidoNotFoundException(String message) {
		super(message);
	}
}
