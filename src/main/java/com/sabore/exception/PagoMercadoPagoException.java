/*
 * Excepción de dominio del flujo de pago con Mercado Pago: falta de token, error al crear la
 * preferencia, ausencia de init_point, payment_id inválido o pago que no pertenece al pedido.
 * No expone detalles internos de Mercado Pago al usuario ("Error al realizar pago").
 */
package com.sabore.exception;

public class PagoMercadoPagoException extends RuntimeException {

	public PagoMercadoPagoException(String message) {
		super(message);
	}
}
