/*
 * DTO de salida con los datos públicos del administrador (sin contraseña).
 */
package com.sabore.usuarios.administradores.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.usuarios.administradores.Administrador;
import com.sabore.usuarios.enums.EstadoUsuario;
import com.sabore.usuarios.enums.Rol;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Administrador del sistema")
public record AdministradorResponse(
		Long id,
		String email,
		String fotoPath,
		String fotoUrl,
		EstadoUsuario estado,
		Rol rol,
		@JsonFormat(pattern = "dd/MM/yyyy HH:mm:ss", timezone = "UTC") Instant creadoEn) {

	public static AdministradorResponse from(Administrador administrador) {
		String path = administrador.getFotoPath();
		String fotoUrl = path != null ? "/administradores/yo/foto" : null;
		return new AdministradorResponse(
				administrador.getId(),
				administrador.getEmail(),
				path,
				fotoUrl,
				administrador.getEstado(),
				administrador.getRol(),
				administrador.getCreadoEn());
	}
}
