/*
 * Usuario con rol ADMINISTRADOR: cuenta interna sin atributos adicionales a Usuario.
 */
package com.sabore.usuarios.administradores;

import com.sabore.usuarios.Usuario;
import com.sabore.usuarios.enums.Rol;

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
