/*
 * Plataforma que originó el pedido. Determina las back_urls de la preferencia de Checkout Pro:
 * WEB vuelve al front web (https), MOBILE vuelve a la app vía el endpoint puente /pagos/mp-return
 * (Mercado Pago no admite esquemas custom como webmobile:// en back_urls).
 */
package com.sabore.enums;

public enum PlataformaPedido {
	WEB,
	MOBILE
}
