/*
 * Usuario con rol CLIENTE: datos personales, dirección y verificación.
 */
package com.sabore.usuario.cliente;

import com.sabore.enums.Rol;

import java.time.LocalDate;

import com.sabore.usuario.Direccion;
import com.sabore.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
		name = "clientes",
		uniqueConstraints = @UniqueConstraint(name = "uk_clientes_ci", columnNames = "ci"))
@PrimaryKeyJoinColumn(name = "id")
public class Cliente extends Usuario {

	@Column(name = "nombre", nullable = false, length = 50)
	private String nombre;

	@Column(name = "apellido", nullable = false, length = 50)
	private String apellido;

	@Column(name = "ci", nullable = false)
	private Long ci;

	@Column(name = "cupon", nullable = false)
	private float cupon = 0f;

	@Embedded
	private Direccion direccion;

	@Column(name = "fecha_nacimiento", nullable = false)
	private LocalDate fechaNacimiento;

	@Column(name = "codigo_verificacion", nullable = true, length = 8)
	private String codigoVerificacion;

	@Column(name = "verificado", nullable = false)
	private boolean verificado = false;

	protected Cliente() {
	}

	public Cliente(
			String email,
			String passwordHash,
			String nombre,
			String apellido,
			Long ci,
			Direccion direccion,
			LocalDate fechaNacimiento,
			Boolean verificado) {
		super(email, passwordHash, Rol.CLIENTE);
		this.nombre = nombre;
		this.apellido = apellido;
		this.ci = ci;
		this.direccion = direccion;
		this.fechaNacimiento = fechaNacimiento;
		this.codigoVerificacion = "123";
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

	public float getCupon() {
		return cupon;
	}

	public void setCupon(float cupon) {
		this.cupon = cupon;
	}

	public Direccion getDireccion() {
		return direccion;
	}

	public void setDireccion(Direccion direccion) {
		this.direccion = direccion;
	}

	public LocalDate getFechaNacimiento() {
		return fechaNacimiento;
	}

	public void setFechaNacimiento(LocalDate fechaNacimiento) {
		this.fechaNacimiento = fechaNacimiento;
	}

	public String getCodigoVerificacion() {
		return codigoVerificacion;
	}

	public void setVerificado(boolean isVerificado){
		this.verificado = isVerificado;
	}

	public boolean isVerificado() {
		return verificado;
	}



	public void aumentarCupon(float cantidad) {
		this.cupon += cantidad;
	}

}
