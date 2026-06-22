/*
 * Builder de Promocion para tests: requiere el Local dueño; vigencia junio/2026 por defecto.
 * build() devuelve la entidad transitoria; withId(...) fija el id por reflexión.
 */
package com.sabore.support;

import java.time.LocalDate;

import org.springframework.test.util.ReflectionTestUtils;

import com.sabore.enums.DiaSemana;
import com.sabore.promocion.Promocion;
import com.sabore.usuario.local.Local;

public final class PromocionBuilder {

	private final Local local;
	private LocalDate fechaInicio = LocalDate.of(2026, 6, 1);
	private LocalDate fechaFin = LocalDate.of(2026, 6, 30);
	private DiaSemana diaAplica = null;
	private int porcentajeDescuento = 15;
	private Long id;

	private PromocionBuilder(Local local) {
		this.local = local;
	}

	public static PromocionBuilder unaPromocion(Local local) {
		return new PromocionBuilder(local);
	}

	public PromocionBuilder fechaInicio(LocalDate fechaInicio) {
		this.fechaInicio = fechaInicio;
		return this;
	}

	public PromocionBuilder fechaFin(LocalDate fechaFin) {
		this.fechaFin = fechaFin;
		return this;
	}

	public PromocionBuilder diaAplica(DiaSemana diaAplica) {
		this.diaAplica = diaAplica;
		return this;
	}

	public PromocionBuilder porcentajeDescuento(int porcentajeDescuento) {
		this.porcentajeDescuento = porcentajeDescuento;
		return this;
	}

	/** Fija el id por reflexión: úsalo en tests unitarios (sin persistir). */
	public PromocionBuilder withId(long id) {
		this.id = id;
		return this;
	}

	public Promocion build() {
		Promocion promocion = new Promocion(local, fechaInicio, fechaFin, diaAplica, porcentajeDescuento);
		if (id != null) {
			ReflectionTestUtils.setField(promocion, "id", id);
		}
		return promocion;
	}
}
