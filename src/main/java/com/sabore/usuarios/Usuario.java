/*
 * Entidad JPA base de cuentas: email, contraseña hasheada, foto, estado y rol.
 * Herencia JOINED; subtipos como Cliente en tabla propia.
 */
package com.sabore.usuarios;

import com.sabore.usuarios.enums.EstadoUsuario;
import com.sabore.usuarios.enums.Rol;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
		name = "usuarios",
		uniqueConstraints = @UniqueConstraint(name = "uk_usuarios_email", columnNames = "email"))
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "email", nullable = false, length = 255)
	private String email;

	@Column(name = "contrasena_hash", nullable = false, length = 255)
	private String passwordHash;

	/** Avatar de perfil en disco (no confundir con imágenes de producto en solicitudes de local). */
	@Column(name = "ruta_foto", length = 500)
	private String fotoPath;

	@Enumerated(EnumType.STRING)
	@Column(name = "estado", nullable = false, length = 20)
	private EstadoUsuario estado = EstadoUsuario.HABILITADO;

	@Enumerated(EnumType.STRING)
	@Column(name = "rol", nullable = false, length = 20)
	private Rol rol;

	@Column(name = "creado_en", nullable = false, updatable = false)
	private Instant creadoEn;

	protected Usuario() {
	}

	protected Usuario(String email, String passwordHash, Rol rol) {
		this.email = email;
		this.passwordHash = passwordHash;
		this.rol = rol;
	}

	@PrePersist
	void onCreate() {
		if (creadoEn == null) {
			creadoEn = Instant.now();
		}
		if (estado == null) {
			estado = EstadoUsuario.HABILITADO;
		}
	}

	public Long getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public void setPasswordHash(String passwordHash) {
		this.passwordHash = passwordHash;
	}

	public String getFotoPath() {
		return fotoPath;
	}

	public void setFotoPath(String fotoPath) {
		this.fotoPath = fotoPath;
	}

	public EstadoUsuario getEstado() {
		return estado;
	}

	public void setEstado(EstadoUsuario estado) {
		this.estado = estado;
	}

	public Rol getRol() {
		return rol;
	}

	public Instant getCreadoEn() {
		return creadoEn;
	}
}
