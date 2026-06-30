/*
 * Tests unitarios del mapper SolicitudResponse: orden de imágenes por orden y mapeo de campos.
 */
package com.sabore.solicitud;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.sabore.enums.EstadoSolicitud;
import com.sabore.usuario.local.Local;

class SolicitudResponseTest {

	@Test
	void from_ordenaImagenesPorOrdenAunqueEntrenDesordenadas() {
		SolicitudImagen img2 = new SolicitudImagen("ruta-2", 2);
		SolicitudImagen img0 = new SolicitudImagen("ruta-0", 0);
		SolicitudImagen img1 = new SolicitudImagen("ruta-1", 1);
		Solicitud solicitud = unaSolicitud(List.of(img2, img0, img1));

		SolicitudResponse response = SolicitudResponse.from(solicitud);

		assertThat(response.imagenes()).containsExactly("ruta-0", "ruta-1", "ruta-2");
	}

	@Test
	void from_sinImagenes_devuelveListaVacia() {
		Solicitud solicitud = unaSolicitud(List.of());

		SolicitudResponse response = SolicitudResponse.from(solicitud);

		assertThat(response.imagenes()).isEmpty();
	}

	@Test
	void from_mapeaTodosLosCamposDeLaSolicitud() {
		Instant creadoEn = Instant.parse("2026-06-29T12:00:00Z");
		Solicitud solicitud = unaSolicitudCon(10L, 7L, "Descripción", EstadoSolicitud.APROBADO, creadoEn, List.of());

		SolicitudResponse response = SolicitudResponse.from(solicitud);

		assertThat(response.id()).isEqualTo(10L);
		assertThat(response.localId()).isEqualTo(7L);
		assertThat(response.descripcion()).isEqualTo("Descripción");
		assertThat(response.estado()).isEqualTo(EstadoSolicitud.APROBADO);
		assertThat(response.creadoEn()).isEqualTo(creadoEn);
	}

	private static Solicitud unaSolicitud(List<SolicitudImagen> imagenes) {
		return unaSolicitudCon(1L, 1L, "d", EstadoSolicitud.PENDIENTE, Instant.EPOCH, imagenes);
	}

	private static Solicitud unaSolicitudCon(Long id, Long localId, String descripcion, EstadoSolicitud estado,
			Instant creadoEn, List<SolicitudImagen> imagenes) {
		Local local = mock(Local.class);
		when(local.getId()).thenReturn(localId);
		Solicitud solicitud = mock(Solicitud.class);
		when(solicitud.getId()).thenReturn(id);
		when(solicitud.getLocal()).thenReturn(local);
		when(solicitud.getDescripcion()).thenReturn(descripcion);
		when(solicitud.getEstado()).thenReturn(estado);
		when(solicitud.getCreadoEn()).thenReturn(creadoEn);
		when(solicitud.getImagenes()).thenReturn(imagenes);
		return solicitud;
	}
}
