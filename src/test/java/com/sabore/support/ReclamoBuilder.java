/*
 * Builder de Reclamo para tests: requiere el Cliente y el Pedido reclamado.
 * Nace EN_ESPERA. build() devuelve la entidad transitoria; withId(...) fija el id por reflexión.
 */
package com.sabore.support;

import org.springframework.test.util.ReflectionTestUtils;

import com.sabore.enums.EstadoReclamo;
import com.sabore.pedido.Pedido;
import com.sabore.postventa.Reclamo;
import com.sabore.usuario.cliente.Cliente;

public final class ReclamoBuilder {

	private final Cliente cliente;
	private final Pedido pedido;
	private String motivo = "El pedido llegó incompleto, faltan productos.";
	private EstadoReclamo estadoReclamo = EstadoReclamo.EN_ESPERA;
	private Long id;

	private ReclamoBuilder(Cliente cliente, Pedido pedido) {
		this.cliente = cliente;
		this.pedido = pedido;
	}

	public static ReclamoBuilder unReclamo(Cliente cliente, Pedido pedido) {
		return new ReclamoBuilder(cliente, pedido);
	}

	public ReclamoBuilder motivo(String motivo) {
		this.motivo = motivo;
		return this;
	}

	public ReclamoBuilder estadoReclamo(EstadoReclamo estadoReclamo) {
		this.estadoReclamo = estadoReclamo;
		return this;
	}

	/** Fija el id por reflexión: úsalo en tests unitarios (sin persistir). */
	public ReclamoBuilder withId(long id) {
		this.id = id;
		return this;
	}

	public Reclamo build() {
		Reclamo reclamo = new Reclamo(cliente, pedido, motivo, "");
		reclamo.setEstadoReclamo(estadoReclamo);
		if (id != null) {
			ReflectionTestUtils.setField(reclamo, "id", id);
		}
		return reclamo;
	}
}
