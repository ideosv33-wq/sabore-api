/*
 * DTO de salida con los datos públicos del local autenticado (sin contraseña).
 */
package com.sabore.usuario.local;

import java.time.Instant;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.MetodoPago;
import com.sabore.enums.Rol;

import com.sabore.usuario.DireccionResponse;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Local registrado")
public record LocalResponse(
		Long id,
		String email,
		String fotoPath,
		String fotoUrl,
		EstadoUsuario estado,
		Rol rol,
		@JsonFormat(pattern = "dd/MM/yyyy HH:mm:ss", timezone = "America/Montevideo") Instant creadoEn,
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
		float precioKM) {

	public static LocalResponse from(Local local) {
		String path = local.getFotoPath();
		String fotoUrl = path != null ? "/locales/yo/foto" : null;
		return new LocalResponse(
				local.getId(),
				local.getEmail(),
				path,
				fotoUrl,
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
				local.getPrecioKM());
	}
}
