/*
 * Promoción creada por un local: vigencia, día opcional de la semana y porcentaje de descuento.
 */
package com.sabore.promocion;

import java.time.LocalDate;

import com.sabore.enums.DiaSemana;

import com.sabore.usuario.local.Local;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "promociones")
public class Promocion {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "local_id", nullable = false)
	private Local local;

	@Column(name = "fecha_inicio", nullable = false)
	private LocalDate fechaInicio;

	@Column(name = "fecha_fin", nullable = false)
	private LocalDate fechaFin;

	@Enumerated(EnumType.STRING)
	@Column(name = "dia_aplica", length = 20)
	private DiaSemana diaAplica;

	@Column(name = "porcentaje_descuento", nullable = false)
	private int porcentajeDescuento;

	protected Promocion() {
	}

	public Promocion(
			Local local,
			LocalDate fechaInicio,
			LocalDate fechaFin,
			DiaSemana diaAplica,
			int porcentajeDescuento) {
		this.local = local;
		this.fechaInicio = fechaInicio;
		this.fechaFin = fechaFin;
		this.diaAplica = diaAplica;
		this.porcentajeDescuento = porcentajeDescuento;
	}

	public Long getId() {
		return id;
	}

	public Local getLocal() {
		return local;
	}

	public LocalDate getFechaInicio() {
		return fechaInicio;
	}

	public void setFechaInicio(LocalDate fechaInicio) {
		this.fechaInicio = fechaInicio;
	}

	public LocalDate getFechaFin() {
		return fechaFin;
	}

	public void setFechaFin(LocalDate fechaFin) {
		this.fechaFin = fechaFin;
	}

	public DiaSemana getDiaAplica() {
		return diaAplica;
	}

	public void setDiaAplica(DiaSemana diaAplica) {
		this.diaAplica = diaAplica;
	}

	public int getPorcentajeDescuento() {
		return porcentajeDescuento;
	}

	public void setPorcentajeDescuento(int porcentajeDescuento) {
		this.porcentajeDescuento = porcentajeDescuento;
	}
}
