/*
 * Dirección embebida en la entidad Cliente.
 */
package com.sabore.usuarios.clientes;

import com.sabore.usuarios.enums.Departamento;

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

	@Column(name = "apto", nullable = false)
	private int apto;

	protected Direccion() {
	}

	public Direccion(Departamento departamento, String localidad, String calle, int numero, int apto) {
		this.departamento = departamento;
		this.localidad = localidad;
		this.calle = calle;
		this.numero = numero;
		this.apto = apto;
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

	public int getApto() {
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

	public void setApto(int apto) {
		this.apto = apto;
	}
}
