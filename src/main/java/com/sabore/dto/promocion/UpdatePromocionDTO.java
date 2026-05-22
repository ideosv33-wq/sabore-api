/*
 * DTO de entrada para actualizar una promoción del local autenticado.
 */
package com.sabore.dto.promocion;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.sabore.model.enums.DiaSemana;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@Schema(description = "Actualización parcial de promoción")
public class UpdatePromocionDTO {

	@JsonFormat(pattern = "dd/MM/yyyy")
	@Schema(example = "01/06/2026")
	private LocalDate fechaInicio;

	@JsonFormat(pattern = "dd/MM/yyyy")
	@Schema(example = "30/06/2026")
	private LocalDate fechaFin;

	@Min(value = 1, message = "El porcentaje de descuento debe ser entre 1 y 100.")
	@Max(value = 100, message = "El porcentaje de descuento debe ser entre 1 y 100.")
	@Schema(example = "20")
	private Integer porcentajeDescuento;

	@Schema(
			example = "VIERNES",
			nullable = true,
			description = "Día concreto, o null para todos los días. Omitir la propiedad para no cambiar.")
	private DiaSemana diaAplica;

	private boolean diaAplicaSpecified;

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

	public Integer getPorcentajeDescuento() {
		return porcentajeDescuento;
	}

	public void setPorcentajeDescuento(Integer porcentajeDescuento) {
		this.porcentajeDescuento = porcentajeDescuento;
	}

	public DiaSemana getDiaAplica() {
		return diaAplica;
	}

	@JsonProperty("diaAplica")
	public void setDiaAplica(DiaSemana diaAplica) {
		this.diaAplica = diaAplica;
		this.diaAplicaSpecified = true;
	}

	public boolean isDiaAplicaSpecified() {
		return diaAplicaSpecified;
	}
}
