/*
 * DTO de salida administrativo de un local, con foto embebida como data URI.
 */
package com.sabore.usuario.administrador;

import java.time.Instant;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.MetodoPago;
import com.sabore.enums.Rol;
import com.sabore.usuario.DireccionResponse;
import com.sabore.usuario.local.Local;
import com.sabore.util.ImagenArchivoSupport;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Local en listado o detalle administrativo")
public record LocalAdministradorResponse(
		Long id,
		String email,
		EstadoUsuario estado,
		Rol rol,
		@JsonFormat(pattern = "dd/MM/yyyy HH:mm:ss", timezone = "UTC") Instant creadoEn,
		String nombre,
		DireccionResponse direccion,
		String razonSocial,
		String rut,
		String nombreBanco,
		String cuentaBancaria,
		Set<MetodoPago> metodosDePago,
		DisponibilidadLocal estaDisponible,
		EstadoLocal estaHabilitado,
		int calificacion,
		float comision,
		int rangoKM,
		float precioKM,
		@Schema(description = "Imagen embebida lista para img src, o null si incluirFoto=false y sin archivo")
				String fotoDataUri)
		implements UsuarioAdministradorItemResponse {

	private static final String FOTO_DEFAULT = "default.jpg";

	public static LocalAdministradorResponse from(Local local, boolean incluirFoto, ImagenArchivoSupport imagenSupport) {
		String fotoDataUri = incluirFoto
				? imagenSupport.toDataUriOrDefault(local.getFotoPath(), FOTO_DEFAULT)
				: null;
		return new LocalAdministradorResponse(
				local.getId(),
				local.getEmail(),
				local.getEstado(),
				local.getRol(),
				local.getCreadoEn(),
				local.getNombre(),
				DireccionResponse.from(local.getDireccion()),
				local.getRazonSocial(),
				local.getRut(),
				local.getNombreBanco(),
				local.getCuentaBancaria(),
				local.getMetodosDePago(),
				local.getEstaDisponible(),
				local.getEstaHabilitado(),
				local.getCalificacion(),
				local.getComision(),
				local.getRangoKM(),
				local.getPrecioKM(),
				fotoDataUri);
	}
}
