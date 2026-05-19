/*
 * Usuario con rol ADMINISTRADOR: cuenta interna sin atributos adicionales a Usuario.
 */
package com.sabore.model;

import com.sabore.model.Usuario;
import com.sabore.model.enums.Rol;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "administradores")
@PrimaryKeyJoinColumn(name = "id")
public class Administrador extends Usuario {

	protected Administrador() {
	}

	public Administrador(String email, String passwordHash) {
		super(email, passwordHash, Rol.ADMINISTRADOR);
	}
}
