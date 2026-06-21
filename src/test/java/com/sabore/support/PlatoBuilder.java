/*
 * Builder de Plato para tests: requiere el Local dueño; defaults disponibles.
 * build() devuelve la entidad transitoria; withId(...) fija el id por reflexión.
 */
package com.sabore.support;

import org.springframework.test.util.ReflectionTestUtils;

import com.sabore.plato.Plato;
import com.sabore.usuario.local.Local;

public final class PlatoBuilder {

	private final Local local;
	private String nombre = "Milanesa";
	private String descripcion = "Descripción de prueba";
	private float precio = 100f;
	private boolean estaDisponible = true;
	private Long id;

	private PlatoBuilder(Local local) {
		this.local = local;
	}

	public static PlatoBuilder unPlato(Local local) {
		return new PlatoBuilder(local);
	}

	public PlatoBuilder nombre(String nombre) {
		this.nombre = nombre;
		return this;
	}

	public PlatoBuilder descripcion(String descripcion) {
		this.descripcion = descripcion;
		return this;
	}

	public PlatoBuilder precio(float precio) {
		this.precio = precio;
		return this;
	}

	public PlatoBuilder estaDisponible(boolean estaDisponible) {
		this.estaDisponible = estaDisponible;
		return this;
	}

	/** Fija el id por reflexión: úsalo en tests unitarios (sin persistir). */
	public PlatoBuilder withId(long id) {
		this.id = id;
		return this;
	}

	public Plato build() {
		Plato plato = new Plato(local, nombre, descripcion, precio);
		plato.setEstaDisponible(estaDisponible);
		if (id != null) {
			ReflectionTestUtils.setField(plato, "id", id);
		}
		return plato;
	}
}
