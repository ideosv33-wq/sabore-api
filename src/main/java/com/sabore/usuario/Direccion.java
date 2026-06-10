/*
 * Dirección embebida en la entidad Cliente.
 */
package com.sabore.usuario;

import com.sabore.enums.Departamento;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Embeddable
public class Direccion {

	@Enumerated(EnumType.STRING)
	@Column(name = "departamento", nullable = false, length = 30)
	private Departamento departamento;

	@Column(name = "localidad", nullable = false, length = 100)
	private String localidad;

	@Column(name = "calle", nullable = false, length = 150)
	private String calle;

	@Column(name = "numero", nullable = false)
	private int numero;

	@Column(name = "apto", nullable = true)
	private Integer apto;

	@Column(name = "lat", nullable = true)
	private Double lat;

	@Column(name = "lon", nullable = true)
	private Double lon;

	protected Direccion() {
	}

	public Direccion(Departamento departamento, String localidad, String calle, int numero, Integer apto) {
		this.departamento = departamento;
		this.localidad = localidad;
		this.calle = calle;
		this.numero = numero;
		this.apto = apto;
	}

	public Direccion(Departamento departamento, String localidad, String calle, int numero, Integer apto, Double lat, Double lon) {
		this.departamento = departamento;
		this.localidad = localidad;
		this.calle = calle;
		this.numero = numero;
		this.apto = apto;
		this.lat = lat;
		this.lon = lon;
	}

	public Departamento getDepartamento() {
		return departamento;
	}

	public String getLocalidad() {
		return localidad;
	}

	public String getCalle() {
		return calle;
	}

	public int getNumero() {
		return numero;
	}

	public Integer getApto() {
		return apto;
	}

	public void setDepartamento(Departamento departamento) {
		this.departamento = departamento;
	}

	public void setLocalidad(String localidad) {
		this.localidad = localidad;
	}

	public void setCalle(String calle) {
		this.calle = calle;
	}

	public void setNumero(int numero) {
		this.numero = numero;
	}

	public void setApto(Integer apto) {
		this.apto = apto;
	}

	public Double getLat() {
		return lat;
	}

	public void setLat(Double lat) {
		this.lat = lat;
	}

	public Double getLon() {
		return lon;
	}

	public void setLon(Double lon) {
		this.lon = lon;
	}
}
