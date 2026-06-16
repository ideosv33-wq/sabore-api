/*
 * Criterios opcionales de filtro para el listado administrativo de clientes (combinados con AND).
 */
package com.sabore.usuario.administrador;

import java.time.Instant;
import java.time.LocalDate;

import com.sabore.enums.Departamento;
import com.sabore.enums.EstadoUsuario;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Filtros opcionales del listado administrativo de clientes")
public class FilterClienteAdministradorDTO {

	private Long id;
	private String email;
	private EstadoUsuario estado;
	private Boolean verificado;
	private String nombre;
	private String apellido;
	private Long ci;
	private Float cuponMin;
	private Float cuponMax;
	private Departamento departamento;
	private String localidad;
	private String calle;
	private Integer numero;
	private Integer apto;
	private LocalDate fechaNacimientoDesde;
	private LocalDate fechaNacimientoHasta;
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

	public Boolean getVerificado() {
		return verificado;
	}

	public void setVerificado(Boolean verificado) {
		this.verificado = verificado;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public String getApellido() {
		return apellido;
	}

	public void setApellido(String apellido) {
		this.apellido = apellido;
	}

	public Long getCi() {
		return ci;
	}

	public void setCi(Long ci) {
		this.ci = ci;
	}

	public Float getCuponMin() {
		return cuponMin;
	}

	public void setCuponMin(Float cuponMin) {
		this.cuponMin = cuponMin;
	}

	public Float getCuponMax() {
		return cuponMax;
	}

	public void setCuponMax(Float cuponMax) {
		this.cuponMax = cuponMax;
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

	public LocalDate getFechaNacimientoDesde() {
		return fechaNacimientoDesde;
	}

	public void setFechaNacimientoDesde(LocalDate fechaNacimientoDesde) {
		this.fechaNacimientoDesde = fechaNacimientoDesde;
	}

	public LocalDate getFechaNacimientoHasta() {
		return fechaNacimientoHasta;
	}

	public void setFechaNacimientoHasta(LocalDate fechaNacimientoHasta) {
		this.fechaNacimientoHasta = fechaNacimientoHasta;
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
