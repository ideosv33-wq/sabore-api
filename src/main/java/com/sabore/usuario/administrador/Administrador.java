/*
 * Usuario con rol ADMINISTRADOR: cuenta interna sin atributos adicionales a Usuario.
 */
package com.sabore.usuario.administrador;

import com.sabore.enums.Rol;

import com.sabore.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "administradores")
@PrimaryKeyJoinColumn(name = "id")
public class Administrador extends Usuario {

	@Column(name = "debe_cambiar_contrasena", nullable = false, columnDefinition = "boolean not null default false")
	private boolean debeCambiarContrasena = false;

	protected Administrador() {
	}

	public Administrador(String email, String passwordHash) {
		super(email, passwordHash, Rol.ADMINISTRADOR);
	}

	public boolean isDebeCambiarContrasena() {
		return debeCambiarContrasena;
	}

	public void setDebeCambiarContrasena(boolean debeCambiarContrasena) {
		this.debeCambiarContrasena = debeCambiarContrasena;
	}
}
