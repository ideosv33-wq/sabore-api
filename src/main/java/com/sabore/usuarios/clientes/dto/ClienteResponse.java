/*
 * DTO de salida con los datos públicos de un cliente (sin contraseña).
 */
package com.sabore.usuarios.clientes.dto;

import java.time.Instant;
import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.usuarios.clientes.Cliente;
import com.sabore.usuarios.enums.EstadoUsuario;
import com.sabore.usuarios.enums.Rol;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Cliente registrado")
public record ClienteResponse(
		Long id,
		String email,
		String fotoPath,
		String fotoUrl,
		EstadoUsuario estado,
		Rol rol,
		@JsonFormat(pattern = "dd/MM/yyyy HH:mm:ss", timezone = "UTC") Instant creadoEn,
		String nombre,
		String apellido,
		Long ci,
		float cupon,
		DireccionResponse direccion,
		@JsonFormat(pattern = "dd/MM/yyyy") LocalDate fechaNacimiento,
		boolean verificado) {

	public static ClienteResponse from(Cliente cliente) {
		return from(cliente, null);
	}

	public static ClienteResponse from(Cliente cliente, String fotoUrl) {
		String path = cliente.getFotoPath();
		String resolvedUrl = fotoUrl;
		if (resolvedUrl == null && path != null) {
			resolvedUrl = "/media/fotos/" + cliente.getId();
		}
		return new ClienteResponse(
				cliente.getId(),
				cliente.getEmail(),
				path,
				resolvedUrl,
				cliente.getEstado(),
				cliente.getRol(),
				cliente.getCreadoEn(),
				cliente.getNombre(),
				cliente.getApellido(),
				cliente.getCi(),
				cliente.getCupon(),
				DireccionResponse.from(cliente.getDireccion()),
				cliente.getFechaNacimiento(),
				cliente.isVerificado());
	}
}
