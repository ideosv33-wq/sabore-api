/*
 * Builder de Pedido para tests: requiere Cliente y Local dueños.
 * Nace ENTREGADO + pago APROBADO (apto para reclamos/calificaciones).
 * build() devuelve la entidad transitoria; withId(...) fija el id por reflexión.
 */
package com.sabore.support;

import java.time.Instant;
import java.time.LocalDate;

import org.springframework.test.util.ReflectionTestUtils;

import com.sabore.config.JacksonConfig;
import com.sabore.enums.EstadoPago;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.MetodoPago;
import com.sabore.pedido.Pedido;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.local.Local;

public final class PedidoBuilder {

	private final Cliente cliente;
	private final Local local;
	private MetodoPago metodoPago = MetodoPago.EFECTIVO;
	private EstadoPedido estadoPedido = EstadoPedido.ENTREGADO;
	private EstadoPago estadoPago = EstadoPago.APROBADO;
	private float total = 500f;
	private Instant fecha = LocalDate.of(2026, 1, 1).atTime(12, 0).atZone(JacksonConfig.ZONA_APP).toInstant();
	private Long id;

	private PedidoBuilder(Cliente cliente, Local local) {
		this.cliente = cliente;
		this.local = local;
	}

	public static PedidoBuilder unPedido(Cliente cliente, Local local) {
		return new PedidoBuilder(cliente, local);
	}

	public PedidoBuilder metodoPago(MetodoPago metodoPago) {
		this.metodoPago = metodoPago;
		return this;
	}

	public PedidoBuilder estadoPedido(EstadoPedido estadoPedido) {
		this.estadoPedido = estadoPedido;
		return this;
	}

	public PedidoBuilder estadoPago(EstadoPago estadoPago) {
		this.estadoPago = estadoPago;
		return this;
	}

	public PedidoBuilder total(float total) {
		this.total = total;
		return this;
	}

	public PedidoBuilder fecha(Instant fecha) {
		this.fecha = fecha;
		return this;
	}

	/** Fija el id por reflexión: úsalo en tests unitarios (sin persistir). */
	public PedidoBuilder withId(long id) {
		this.id = id;
		return this;
	}

	public Pedido build() {
		Pedido pedido = new Pedido(cliente, local, metodoPago);
		pedido.setEstadoPedido(estadoPedido);
		pedido.setEstadoPago(estadoPago);
		pedido.setTotal(total);
		pedido.setFecha(fecha);
		if (id != null) {
			ReflectionTestUtils.setField(pedido, "id", id);
		}
		return pedido;
	}
}
