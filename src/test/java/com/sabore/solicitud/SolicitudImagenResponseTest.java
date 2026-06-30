/*
 * Tests unitarios del mapper SolicitudImagenResponse: construcción de URL en ambas sobrecargas de from.
 */
package com.sabore.solicitud;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

class SolicitudImagenResponseTest {

	@Test
	void from_imagen_construyeUrlConElSolicitudIdDeLaImagen() {
		Solicitud solicitud = mock(Solicitud.class);
		when(solicitud.getId()).thenReturn(5L);
		SolicitudImagen imagen = mock(SolicitudImagen.class);
		when(imagen.getSolicitud()).thenReturn(solicitud);
		when(imagen.getOrden()).thenReturn(2);

		SolicitudImagenResponse response = SolicitudImagenResponse.from(imagen);

		assertThat(response.orden()).isEqualTo(2);
		assertThat(response.url()).isEqualTo("/locales/solicitudes/5/imagenes/2");
	}

	@Test
	void from_solicitudIdEImagen_construyeUrlConElIdPorParametro() {
		SolicitudImagen imagen = mock(SolicitudImagen.class);
		when(imagen.getOrden()).thenReturn(3);

		SolicitudImagenResponse response = SolicitudImagenResponse.from(7L, imagen);

		assertThat(response.orden()).isEqualTo(3);
		assertThat(response.url()).isEqualTo("/locales/solicitudes/7/imagenes/3");
	}

	@Test
	void ambasSobrecargas_producenMismaRespuesta_cuandoCoincideElSolicitudId() {
		Solicitud solicitud = mock(Solicitud.class);
		when(solicitud.getId()).thenReturn(9L);
		SolicitudImagen imagen = mock(SolicitudImagen.class);
		when(imagen.getSolicitud()).thenReturn(solicitud);
		when(imagen.getOrden()).thenReturn(4);

		SolicitudImagenResponse desdeImagen = SolicitudImagenResponse.from(imagen);
		SolicitudImagenResponse desdeId = SolicitudImagenResponse.from(9L, imagen);

		assertThat(desdeImagen).isEqualTo(desdeId);
	}
}
