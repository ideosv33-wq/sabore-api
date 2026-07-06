/*
 * DTO de salida con los datos públicos de un plato del menú.
 */
package com.sabore.plato;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import com.sabore.categoria.CategoriaResponse;
import com.sabore.config.JacksonConfig;
import com.sabore.enums.DiaSemana;
import com.sabore.promocion.PromocionResumenDTO;
import com.sabore.categoria.Categoria;
import com.sabore.promocion.Promocion;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Plato del menú de un local")
public record PlatoResponse(
		Long id,
		Long localId,
		String nombreLocal,
		String nombre,
		String descripcion,
		float precio,
		boolean estaDisponible,
		String rutaImagen,
		String imagenUrl,
		List<CategoriaResponse> categorias,
		List<PromocionResumenDTO> promociones) {

	public PlatoResponse(Long id, Long localId, String nombreLocal, String nombre,
	                     String descripcion, float precio, boolean estaDisponible, String rutaImagen) {
		this(id, localId, nombreLocal, nombre, descripcion, precio, estaDisponible, rutaImagen, null, List.of(), List.of());
	}

	public static PlatoResponse from(Plato plato) {
		return from(plato, null);
	}

	public static PlatoResponse from(Plato plato, String imagenUrl) {
		String path = plato.getRutaImagen();
		String resolvedUrl = imagenUrl;
		if (resolvedUrl == null && path != null && !path.isBlank()) {
			resolvedUrl = "/locales/yo/platos/" + plato.getId() + "/imagen";
		}

		List<CategoriaResponse> categoriasDto = plato.getCategorias().stream()
				.sorted(Comparator.comparing(Categoria::getNombre))
				.map(CategoriaResponse::from)
				.toList();

		LocalDate today = LocalDate.now(JacksonConfig.ZONA_APP);
		DiaSemana hoy = switch (today.getDayOfWeek()) {
			case MONDAY    -> DiaSemana.LUNES;
			case TUESDAY   -> DiaSemana.MARTES;
			case WEDNESDAY -> DiaSemana.MIERCOLES;
			case THURSDAY  -> DiaSemana.JUEVES;
			case FRIDAY    -> DiaSemana.VIERNES;
			case SATURDAY  -> DiaSemana.SABADO;
			case SUNDAY    -> DiaSemana.DOMINGO;
		};

		List<PromocionResumenDTO> promocionesDto = plato.getPromociones().stream()
				.filter(p -> !today.isBefore(p.getFechaInicio()) && !today.isAfter(p.getFechaFin()))
				.filter(p -> p.getDiaAplica() == null || p.getDiaAplica() == hoy)
				.sorted(Comparator.comparing(Promocion::getFechaInicio).thenComparing(Promocion::getId))
				.map(PromocionResumenDTO::from)
				.toList();

		return new PlatoResponse(
				plato.getId(),
				plato.getLocal().getId(),
				plato.getLocal().getNombre(),
				plato.getNombre(),
				plato.getDescripcion(),
				plato.getPrecio(),
				plato.isEstaDisponible(),
				path,
				resolvedUrl,
				categoriasDto,
				promocionesDto);
	}
}