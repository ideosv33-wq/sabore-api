/*
 * DTO de salida con el detalle completo de una solicitud para revisión del administrador.
 */
package com.sabore.dto.solicitud;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.dto.cliente.DireccionResponse;
import com.sabore.model.Solicitud;
import com.sabore.model.SolicitudImagen;
import com.sabore.model.enums.EstadoLocal;
import com.sabore.model.enums.EstadoSolicitud;
import com.sabore.model.enums.MetodoPago;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Detalle de solicitud de habilitación con datos del local")
public record SolicitudDetalleResponse(
		@Schema(description = "Identificador de la solicitud") Long id,
		@Schema(description = "Estado de la solicitud") EstadoSolicitud estado,
		@JsonFormat(pattern = "dd/MM/yyyy HH:mm:ss", timezone = "UTC")
				@Schema(description = "Fecha de creación")
				Instant creadoEn,
		@Schema(description = "Descripción gastronómica enviada por el local") String descripcion,
		@Schema(description = "Identificador del local") Long localId,
		@Schema(description = "Correo del local") String email,
		@Schema(description = "Nombre comercial") String nombre,
		@Schema(description = "Dirección del local") DireccionResponse direccion,
		@Schema(description = "Razón social") String razonSocial,
		@Schema(description = "RUT") String rut,
		@Schema(description = "Nombre del banco") String nombreBanco,
		@Schema(description = "Cuenta bancaria") String cuentaBancaria,
		@Schema(description = "Métodos de pago aceptados") Set<MetodoPago> metodosDePago,
		@Schema(description = "Rango de kilómetros de delivery") int rangoKM,
		@Schema(description = "Precio por kilómetro") float precioKM,
		@Schema(description = "Habilitación administrativa actual del local") EstadoLocal estaHabilitado,
		@Schema(description = "Imágenes de producto adjuntas") List<SolicitudImagenResponse> imagenes) {

	public static SolicitudDetalleResponse from(Solicitud solicitud) {
		var local = solicitud.getLocal();
		List<SolicitudImagenResponse> imagenes = solicitud.getImagenes().stream()
				.sorted(Comparator.comparingInt(SolicitudImagen::getOrden))
				.map(img -> SolicitudImagenResponse.from(solicitud.getId(), img))
				.toList();
		return new SolicitudDetalleResponse(
				solicitud.getId(),
				solicitud.getEstado(),
				solicitud.getCreadoEn(),
				solicitud.getDescripcion(),
				local.getId(),
				local.getEmail(),
				local.getNombre(),
				DireccionResponse.from(local.getDireccion()),
				local.getRazonSocial(),
				local.getRut(),
				local.getNombreBanco(),
				local.getCuentaBancaria(),
				local.getMetodosDePago(),
				local.getRangoKM(),
				local.getPrecioKM(),
				local.getEstaHabilitado(),
				imagenes);
	}
}
