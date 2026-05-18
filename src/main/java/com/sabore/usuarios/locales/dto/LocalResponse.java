/*
 * DTO de salida con los datos públicos del local autenticado (sin contraseña).
 */
package com.sabore.usuarios.locales.dto;

import java.time.Instant;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.usuarios.clientes.dto.DireccionResponse;
import com.sabore.usuarios.enums.DisponibilidadLocal;
import com.sabore.usuarios.enums.EstadoLocal;
import com.sabore.usuarios.enums.EstadoUsuario;
import com.sabore.usuarios.enums.MetodoPago;
import com.sabore.usuarios.enums.Rol;
import com.sabore.usuarios.locales.Local;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Local registrado")
public record LocalResponse(
		Long id,
		String email,
		String fotoPath,
		String fotoUrl,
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
