/*
 * DTO de salida administrativo de un cliente, con foto embebida como data URI.
 */
package com.sabore.usuario.administrador;

import java.time.Instant;
import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.Rol;
import com.sabore.calificacion.CalificacionGlobalResponse;
import com.sabore.usuario.DireccionResponse;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.util.ImagenArchivoSupport;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Cliente en listado o detalle administrativo")
public record ClienteAdministradorResponse(
		Long id,
		String email,
		EstadoUsuario estado,
		Rol rol,
		@JsonFormat(pattern = "dd/MM/yyyy HH:mm:ss", timezone = "America/Montevideo") Instant creadoEn,
		String nombre,
		String apellido,
		Long ci,
		float cupon,
		DireccionResponse direccion,
		@JsonFormat(pattern = "dd/MM/yyyy") LocalDate fechaNacimiento,
		boolean verificado,
		@Schema(description = "Promedio de calificaciones recibidas de locales (1 a 5, 1 decimal)", example = "4.5")
				double calificacionGlobal,
		@Schema(description = "Cantidad de calificaciones recibidas de locales", example = "12")
				long cantidadCalificaciones,
		@Schema(description = "Imagen embebida lista para img src, o null si incluirFoto=false o sin avatar")
				String fotoDataUri)
		implements UsuarioAdministradorItemResponse {

	public static ClienteAdministradorResponse from(Cliente cliente, boolean incluirFoto, ImagenArchivoSupport imagenSupport) {
		return from(cliente, incluirFoto, imagenSupport, new CalificacionGlobalResponse(0.0, 0L));
	}

	public static ClienteAdministradorResponse from(
			Cliente cliente,
			boolean incluirFoto,
			ImagenArchivoSupport imagenSupport,
			CalificacionGlobalResponse calificacionGlobal) {
		String fotoDataUri = incluirFoto ? imagenSupport.toDataUri(cliente.getFotoPath()) : null;
		return new ClienteAdministradorResponse(
				cliente.getId(),
				cliente.getEmail(),
				cliente.getEstado(),
				cliente.getRol(),
				cliente.getCreadoEn(),
				cliente.getNombre(),
				cliente.getApellido(),
				cliente.getCi(),
				cliente.getCupon(),
				DireccionResponse.from(cliente.getDireccion()),
				cliente.getFechaNacimiento(),
				cliente.isVerificado(),
				calificacionGlobal.calificacionGlobal(),
				calificacionGlobal.cantidadCalificaciones(),
				fotoDataUri);
	}
}
