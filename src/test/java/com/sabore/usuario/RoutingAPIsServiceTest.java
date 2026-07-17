/*
 * Tests unitarios de RoutingAPIsService: geocodificación, rutas TomTom y distancia Haversine.
 * Sustituyen la fábrica estática de HttpClient para usar respuestas JSON controladas y nunca red real.
 */
package com.sabore.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import com.sabore.enums.Departamento;
import com.sabore.exception.DireccionInvalidaException;
import com.sabore.exception.DireccionSinCoordenadasException;
import com.sabore.exception.SinConexionTomTomException;

class RoutingAPIsServiceTest {

	private HttpClient httpClient;
	private MockedStatic<HttpClient> httpClientFactory;
	private RoutingAPIsService service;

	@BeforeEach
	void setUp() {
		httpClient = mock(HttpClient.class);
		httpClientFactory = mockStatic(HttpClient.class);
		httpClientFactory.when(HttpClient::newHttpClient).thenReturn(httpClient);
		service = new RoutingAPIsService();
		ReflectionTestUtils.setField(service, "tomtomApiKey", "tomtom-key-test");
	}

	@AfterEach
	void tearDown() {
		httpClientFactory.close();
	}

	@Test
	void validarDireccion_respuestaValida_noLanza() throws Exception {
		stubBodies(geocodeJson("18 de Julio", 0.95, -34.9, -56.16, "18 de Julio 100"));

		assertThatCode(() -> service.validarDireccion(direccion("18 de Julio")))
				.doesNotThrowAnyException();
	}

	@Test
	void validarDireccion_calleParcialCoincide_noLanza() throws Exception {
		stubBodies(geocodeJson("Rivera", 0.95, -34.9, -56.16, "Av. Rivera 100"));

		assertThatCode(() -> service.validarDireccion(direccion("Avenida Rivera")))
				.doesNotThrowAnyException();
	}

	@ParameterizedTest
	@MethodSource("geocodificacionesInvalidas")
	void validarDireccion_sinResultadoConfiable_lanzaDireccionInvalida(String json) throws Exception {
		stubBodies(json);

		assertThatThrownBy(() -> service.validarDireccion(direccion("18 de Julio")))
				.isInstanceOf(DireccionInvalidaException.class)
				.hasMessageContaining("no fue encontrada");
	}

	@Test
	void validarDireccion_calleDistinta_lanzaDireccionInvalida() throws Exception {
		stubBodies(geocodeJson("Camino Maldonado", 0.95, -34.9, -56.16, "Camino Maldonado 10"));

		assertThatThrownBy(() -> service.validarDireccion(direccion("18 de Julio")))
				.isInstanceOf(DireccionInvalidaException.class);
	}

	@Test
	void validarDireccion_errorIo_lanzaSinConexion() throws Exception {
		whenSend().thenThrow(new IOException("timeout"));

		assertThatThrownBy(() -> service.validarDireccion(direccion("18 de Julio")))
				.isInstanceOf(SinConexionTomTomException.class);
	}

	@Test
	void validarDireccion_interrumpida_lanzaSinConexion() throws Exception {
		whenSend().thenThrow(new InterruptedException("cancelada"));

		assertThatThrownBy(() -> service.validarDireccion(direccion("18 de Julio")))
				.isInstanceOf(SinConexionTomTomException.class);
	}

	@Test
	void geocodificar_respuestaValida_devuelveCoordenada() throws Exception {
		stubBodies(geocodeJson("18 de Julio", 0.99, -34.901, -56.164, "18 de Julio 100, Montevideo"));

		RoutingAPIsService.Coordenada result = service.geocodificar(direccion("18 de Julio"));

		assertThat(result.lat()).isEqualTo(-34.901);
		assertThat(result.lon()).isEqualTo(-56.164);
		assertThat(result.label()).isEqualTo("18 de Julio 100, Montevideo");
	}

	@Test
	void geocodificar_calleDistinta_lanzaDireccionInvalida() throws Exception {
		stubBodies(geocodeJson("Ejido", 0.99, -34.9, -56.17, "Ejido 100"));

		assertThatThrownBy(() -> service.geocodificar(direccion("Rivera")))
				.isInstanceOf(DireccionInvalidaException.class)
				.hasMessageContaining("calle no coincide");
	}

	@Test
	void geocodificar_jsonInvalido_lanzaSinConexion() throws Exception {
		stubBodies("{json-invalido");

		assertThatThrownBy(() -> service.geocodificar(direccion("Rivera")))
				.isInstanceOf(SinConexionTomTomException.class);
	}

	@Test
	void distanciaLinealKm_mismoPunto_devuelveCero() {
		Direccion origen = direccionConCoords("Rivera", -34.9011, -56.1645);
		Direccion destino = direccionConCoords("18 de Julio", -34.9011, -56.1645);

		assertThat(service.distanciaLinealKm(origen, destino)).isZero();
	}

	@Test
	void distanciaLinealKm_puntosConocidos_devuelveDistanciaAproximada() {
		Direccion origen = direccionConCoords("Rivera", -34.9011, -56.1645);
		Direccion destino = direccionConCoords("Ellauri", -34.9172, -56.1590);

		assertThat(service.distanciaLinealKm(origen, destino)).isBetween(1.7, 1.9);
	}

	@ParameterizedTest
	@MethodSource("direccionesSinCoordenadas")
	void distanciaLinealKm_datoFaltante_lanzaDireccionSinCoordenadas(Direccion origen, Direccion destino) {
		assertThatThrownBy(() -> service.distanciaLinealKm(origen, destino))
				.isInstanceOf(DireccionSinCoordenadasException.class);
	}

	@ParameterizedTest
	@MethodSource("rutasValidas")
	void calcularDistancia_respuestasValidas_mapeaRuta(int segundos, String tiempoFormateado) throws Exception {
		stubBodies(
				geocodeJson("Rivera", 0.99, -34.90, -56.16, "Rivera 100"),
				geocodeJson("18 de Julio", 0.98, -34.91, -56.17, "18 de Julio 200"),
				routeJson(12_345, segundos, 120));

		DistanceResponse result = service.calcularDistancia(direccion("Rivera"), direccion("18 de Julio"));

		assertThat(result.getOrigenDireccion()).isEqualTo("Rivera 100");
		assertThat(result.getDestinoDireccion()).isEqualTo("18 de Julio 200");
		assertThat(result.getOrigenLat()).isEqualTo(-34.90);
		assertThat(result.getDestinoLon()).isEqualTo(-56.17);
		assertThat(result.getDistanciaKm()).isEqualTo(12.3);
		assertThat(result.getTiempoSegundos()).isEqualTo(segundos);
		assertThat(result.getTiempoFormateado()).isEqualTo(tiempoFormateado);
		assertThat(result.getDemoraTraficoSegundos()).isEqualTo(120);
	}

	@Test
	void calcularDistancia_sinRutas_lanzaRuntimeException() throws Exception {
		stubBodies(
				geocodeJson("Rivera", 0.99, -34.90, -56.16, "Rivera 100"),
				geocodeJson("18 de Julio", 0.98, -34.91, -56.17, "18 de Julio 200"),
				"{\"routes\":[]}");

		assertThatThrownBy(() -> service.calcularDistancia(direccion("Rivera"), direccion("18 de Julio")))
				.isInstanceOf(RuntimeException.class)
				.hasMessageContaining("No se encontró ruta");
	}

	@Test
	void calcularDistancia_errorIoEnRouting_lanzaSinConexion() throws Exception {
		HttpResponse<String> origen = response(geocodeJson("Rivera", 0.99, -34.90, -56.16, "Rivera 100"));
		HttpResponse<String> destino = response(geocodeJson("18 de Julio", 0.98, -34.91, -56.17,
				"18 de Julio 200"));
		whenSend().thenReturn(origen, destino).thenThrow(new IOException("routing caído"));

		assertThatThrownBy(() -> service.calcularDistancia(direccion("Rivera"), direccion("18 de Julio")))
				.isInstanceOf(SinConexionTomTomException.class);
	}

	private static Stream<String> geocodificacionesInvalidas() {
		return Stream.of(
				"{\"summary\":{\"numResults\":0},\"results\":[]}",
				geocodeJson("18 de Julio", 0.69, -34.9, -56.16, "18 de Julio 100"));
	}

	private static Stream<Arguments> rutasValidas() {
		return Stream.of(
				Arguments.of(900, "15 min"),
				Arguments.of(3660, "1h 1min"));
	}

	private static Stream<Arguments> direccionesSinCoordenadas() {
		Direccion completa = direccionConCoords("Rivera", -34.9, -56.16);
		Direccion sinLat = direccionConCoords("Rivera", null, -56.16);
		Direccion sinLon = direccionConCoords("Rivera", -34.9, null);
		return Stream.of(
				Arguments.of(null, completa),
				Arguments.of(completa, null),
				Arguments.of(sinLat, completa),
				Arguments.of(completa, sinLon));
	}

	private void stubBodies(String... bodies) throws Exception {
		List<HttpResponse<String>> responses = Stream.of(bodies)
				.map(RoutingAPIsServiceTest::response)
				.toList();
		org.mockito.stubbing.OngoingStubbing<HttpResponse<String>> stubbing =
				whenSend().thenReturn(responses.getFirst());
		for (int i = 1; i < responses.size(); i++) {
			stubbing = stubbing.thenReturn(responses.get(i));
		}
	}

	private org.mockito.stubbing.OngoingStubbing<HttpResponse<String>> whenSend() throws Exception {
		return when(httpClient.send(any(HttpRequest.class),
				ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()));
	}

	@SuppressWarnings("unchecked")
	private static HttpResponse<String> response(String body) {
		HttpResponse<String> response = mock(HttpResponse.class);
		when(response.body()).thenReturn(body);
		return response;
	}

	private static Direccion direccion(String calle) {
		return new Direccion(Departamento.MONTEVIDEO, "Centro", calle, 100, 1);
	}

	private static Direccion direccionConCoords(String calle, Double lat, Double lon) {
		return new Direccion(Departamento.MONTEVIDEO, "Centro", calle, 100, 1, lat, lon);
	}

	private static String geocodeJson(String street, double confidence, double lat, double lon, String label) {
		return """
				{
				  "summary": {"numResults": 1},
				  "results": [{
				    "matchConfidence": {"score": %s},
				    "address": {"streetName": "%s", "freeformAddress": "%s"},
				    "position": {"lat": %s, "lon": %s}
				  }]
				}
				""".formatted(confidence, street, label, lat, lon);
	}

	private static String routeJson(int metros, int segundos, int demoraTrafico) {
		return """
				{"routes":[{"summary":{
				  "lengthInMeters":%d,
				  "travelTimeInSeconds":%d,
				  "trafficDelayInSeconds":%d
				}}]}
				""".formatted(metros, segundos, demoraTrafico);
	}
}
