/*
 * Builder de Calificacion para tests: requiere el Local calificado y el Cliente autor.
 * build() devuelve la entidad transitoria; withId(...) fija el id (setter público, sin reflexión).
 */
package com.sabore.support;

import com.sabore.calificacion.Calificacion;
import com.sabore.enums.TipoCalificacion;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.local.Local;

public final class CalificacionBuilder {

	private final Local local;
	private final Cliente cliente;
	private int valor = 5;
	private String descripcion = "Muy rico, todo perfecto";
	private TipoCalificacion tipo = TipoCalificacion.CLIENTE_A_LOCAL;
	private Integer id;

	private CalificacionBuilder(Local local, Cliente cliente) {
		this.local = local;
		this.cliente = cliente;
	}

	public static CalificacionBuilder unaCalificacion(Local local, Cliente cliente) {
		return new CalificacionBuilder(local, cliente);
	}

	public CalificacionBuilder valor(int valor) {
		this.valor = valor;
		return this;
	}

	public CalificacionBuilder descripcion(String descripcion) {
		this.descripcion = descripcion;
		return this;
	}

	public CalificacionBuilder tipo(TipoCalificacion tipo) {
		this.tipo = tipo;
		return this;
	}

	/** Fija el id: úsalo en tests unitarios (sin persistir). */
	public CalificacionBuilder withId(int id) {
		this.id = id;
		return this;
	}

	public Calificacion build() {
		Calificacion calificacion = new Calificacion(valor, descripcion, local, cliente, tipo);
		if (id != null) {
			calificacion.setId(id);
		}
		return calificacion;
	}
}
