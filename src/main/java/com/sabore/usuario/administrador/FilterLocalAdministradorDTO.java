/*
 * Criterios opcionales de filtro para el listado administrativo de locales (combinados con AND).
 */
package com.sabore.usuario.administrador;

import java.time.Instant;

import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.MetodoPago;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Filtros opcionales del listado administrativo de locales")
public class FilterLocalAdministradorDTO {

	private Long id;
	private String email;
	private EstadoUsuario estado;
	private EstadoLocal estaHabilitado;
	private DisponibilidadLocal estaDisponible;
	private String nombre;
	private String razonSocial;
	private String rut;
	private String nombreBanco;
	private String cuentaBancaria;
	private MetodoPago metodoPago;
	private Integer calificacionMin;
	private Integer calificacionMax;
	private Float comisionMin;
	private Float comisionMax;
	private Integer rangoKMMin;
	private Integer rangoKMMax;
	private Float precioKMMin;
	private Float precioKMMax;
	private Departamento departamento;
	private String localidad;
	private String calle;
	private Integer numero;
	private Integer apto;
	private Instant creadoEnDesde;
	private Instant creadoEnHasta;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public EstadoUsuario getEstado() {
		return estado;
	}

	public void setEstado(EstadoUsuario estado) {
		this.estado = estado;
	}

	public EstadoLocal getEstaHabilitado() {
		return estaHabilitado;
	}

	public void setEstaHabilitado(EstadoLocal estaHabilitado) {
		this.estaHabilitado = estaHabilitado;
	}

	public DisponibilidadLocal getEstaDisponible() {
		return estaDisponible;
	}

	public void setEstaDisponible(DisponibilidadLocal estaDisponible) {
		this.estaDisponible = estaDisponible;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public String getRazonSocial() {
		return razonSocial;
	}

	public void setRazonSocial(String razonSocial) {
		this.razonSocial = razonSocial;
	}

	public String getRut() {
		return rut;
	}

	public void setRut(String rut) {
		this.rut = rut;
	}

	public String getNombreBanco() {
		return nombreBanco;
	}

	public void setNombreBanco(String nombreBanco) {
		this.nombreBanco = nombreBanco;
	}

	public String getCuentaBancaria() {
		return cuentaBancaria;
	}

	public void setCuentaBancaria(String cuentaBancaria) {
		this.cuentaBancaria = cuentaBancaria;
	}

	public MetodoPago getMetodoPago() {
		return metodoPago;
	}

	public void setMetodoPago(MetodoPago metodoPago) {
		this.metodoPago = metodoPago;
	}

	public Integer getCalificacionMin() {
		return calificacionMin;
	}

	public void setCalificacionMin(Integer calificacionMin) {
		this.calificacionMin = calificacionMin;
	}

	public Integer getCalificacionMax() {
		return calificacionMax;
	}

	public void setCalificacionMax(Integer calificacionMax) {
		this.calificacionMax = calificacionMax;
	}

	public Float getComisionMin() {
		return comisionMin;
	}

	public void setComisionMin(Float comisionMin) {
		this.comisionMin = comisionMin;
	}

	public Float getComisionMax() {
		return comisionMax;
	}

	public void setComisionMax(Float comisionMax) {
		this.comisionMax = comisionMax;
	}

	public Integer getRangoKMMin() {
		return rangoKMMin;
	}

	public void setRangoKMMin(Integer rangoKMMin) {
		this.rangoKMMin = rangoKMMin;
	}

	public Integer getRangoKMMax() {
		return rangoKMMax;
	}

	public void setRangoKMMax(Integer rangoKMMax) {
		this.rangoKMMax = rangoKMMax;
	}

	public Float getPrecioKMMin() {
		return precioKMMin;
	}

	public void setPrecioKMMin(Float precioKMMin) {
		this.precioKMMin = precioKMMin;
	}

	public Float getPrecioKMMax() {
		return precioKMMax;
	}

	public void setPrecioKMMax(Float precioKMMax) {
		this.precioKMMax = precioKMMax;
	}

	public Departamento getDepartamento() {
		return departamento;
	}

	public void setDepartamento(Departamento departamento) {
		this.departamento = departamento;
	}

	public String getLocalidad() {
		return localidad;
	}

	public void setLocalidad(String localidad) {
		this.localidad = localidad;
	}

	public String getCalle() {
		return calle;
	}

	public void setCalle(String calle) {
		this.calle = calle;
	}

	public Integer getNumero() {
		return numero;
	}

	public void setNumero(Integer numero) {
		this.numero = numero;
	}

	public Integer getApto() {
		return apto;
	}

	public void setApto(Integer apto) {
		this.apto = apto;
	}

	public Instant getCreadoEnDesde() {
		return creadoEnDesde;
	}

	public void setCreadoEnDesde(Instant creadoEnDesde) {
		this.creadoEnDesde = creadoEnDesde;
	}

	public Instant getCreadoEnHasta() {
		return creadoEnHasta;
	}

	public void setCreadoEnHasta(Instant creadoEnHasta) {
		this.creadoEnHasta = creadoEnHasta;
	}
}
