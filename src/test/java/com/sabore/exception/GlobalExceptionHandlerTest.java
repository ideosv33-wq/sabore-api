/*
 * Tests de integración (MockMvc standalone) de GlobalExceptionHandler: cada excepción de dominio
 * se traduce a un ProblemDetail (RFC 7807) con el status y title correctos.
 */
package com.sabore.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.mail.MessagingException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

class GlobalExceptionHandlerTest {

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new ErrorProbeController())
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@ParameterizedTest(name = "[{0}] -> {1}")
	@MethodSource("familias")
	void handler_mapeaExcepcionAProblemDetailConStatusYTitle(String cual, int status, String title) throws Exception {
		mockMvc.perform(get("/test/errors/" + cual))
				.andExpect(status().is(status))
				.andExpect(jsonPath("$.title").value(title));
	}

	static Stream<Arguments> familias() {
		return Stream.of(
				Arguments.of("usuarioNotFound", 404, "Usuario no encontrado"),
				Arguments.of("localNotFound", 404, "Local no encontrado"),
				Arguments.of("solicitudNotFound", 404, "Solicitud no encontrada"),
				Arguments.of("platoNotFound", 404, "Plato no encontrado"),
				Arguments.of("categoriaNotFound", 404, "Categoría no encontrada"),
				Arguments.of("promocionNotFound", 404, "Promoción no encontrada"),
				Arguments.of("noSeEncontraronLocales", 404, "No se encontraron locales"),
				Arguments.of("pedidoNotFound", 404, "Pedido no encontrado"),
				Arguments.of("pedidoEntregadoNotFound", 404, "No se encontro un pedido con estado entregado"),
				Arguments.of("emailYaExiste", 409, "El email ya existe"),
				Arguments.of("ciYaExiste", 409, "La cédula ya existe"),
				Arguments.of("rutYaExiste", 409, "El RUT ya existe"),
				Arguments.of("solicitudYaResuelta", 409, "Solicitud ya resuelta"),
				Arguments.of("platoNombreDuplicado", 409, "Nombre de plato duplicado"),
				Arguments.of("categoriaNombreDuplicado", 409, "Nombre de categoría duplicado"),
				Arguments.of("dataIntegrity", 409, "Conflicto"),
				Arguments.of("clienteYaVerificado", 409, "Cliente ya se encuentra verificado"),
				Arguments.of("codigoExpirado", 409, "El código esta expirado"),
				Arguments.of("codigoInvalido", 409, "El código no es valido"),
				Arguments.of("usuarioNoVerificado", 409, "El cliente no está verificado"),
				Arguments.of("pedidoNoCancelable", 409, "Pedido no cancelable"),
				Arguments.of("platoNoDisponible", 409, "Plato no disponible"),
				Arguments.of("pagoNoAprobado", 409, "El pago del pedido no fue aprobado aun."),
				Arguments.of("pedidoEstadoInvalido", 409, "El estado del pedido es invalido."),
				Arguments.of("reclamoYaExiste", 409, "No puede existir otro reclamo para este pedido y cliente"),
				Arguments.of("favoritoYaExiste", 409, "El plato ya existe como favorito"),
				Arguments.of("direccionInvalida", 422, "Dirección inválida"),
				Arguments.of("metodoPagoNoSoportado", 422, "Método de pago no soportado"),
				Arguments.of("direccionSinCoordenadas", 422, "Dirección sin coordenadas"),
				Arguments.of("imagenInvalida", 400, "Imagen inválida"),
				Arguments.of("imagenesSolicitudInvalida", 400, "Imágenes de solicitud inválidas"),
				Arguments.of("promocionFechasInvalidas", 400, "Fechas de promoción inválidas"),
				Arguments.of("mesInvalido", 400, "Mes inválido"),
				Arguments.of("favoritoNoExiste", 400, "El plato no existe como favorito"),
				Arguments.of("clienteYaCalifico", 400, "Cliente ya calificó ese local"),
				Arguments.of("calificacionNoPertenece", 400, "Calificacion no le pertenece al cliente"),
				Arguments.of("reclamoNotFound", 400, "El reclamo no existe"),
				Arguments.of("reclamoNoAplicable", 400, "No se puede añadir a un reclamo a un pedido no completado"),
				Arguments.of("clienteTienePedidosActivos", 400, "El cliente tiene pedidos activos en este momento."),
				Arguments.of("usuarioBloqueado", 403, "Cuenta bloqueada"),
				Arguments.of("localNoHabilitado", 403, "Local no habilitado"),
				Arguments.of("reclamoNoAutorizado", 403, "El local no tiene acceso a este reclamo"),
				Arguments.of("accessDenied", 403, "Prohibido"),
				Arguments.of("invalidCredentials", 401, "Credenciales inválidas"),
				Arguments.of("messaging", 500, "Error de correo"),
				Arguments.of("pagoMercadoPago", 502, "Error al realizar pago"));
	}

	@Test
	void accessDenied_sinMensaje_devuelveDetailPorDefecto() throws Exception {
		mockMvc.perform(get("/test/errors/accessDeniedSinMensaje"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.detail").value("Acceso denegado"));
	}

	@Test
	void httpMessageNotReadable_retorna400ConPropiedadFormatoFecha() throws Exception {
		mockMvc.perform(post("/test/errors/echo")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{invalido"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Cuerpo de solicitud inválido"))
				.andExpect(jsonPath("$.formatoFecha").value("dd/MM/yyyy"));
	}

	@Test
	void methodArgumentNotValid_retorna400ConErroresPorCampo() throws Exception {
		mockMvc.perform(post("/test/errors/validate")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"nombre\":\"\",\"edad\":0}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Validación fallida"))
				.andExpect(jsonPath("$.errors.nombre").exists())
				.andExpect(jsonPath("$.errors.edad").exists());
	}

	@RestController
	@RequestMapping("/test/errors")
	static class ErrorProbeController {

		@GetMapping("/{cual}")
		void lanzar(@PathVariable String cual) throws MessagingException {
			switch (cual) {
				case "usuarioNotFound" -> throw new UsuarioNotFoundException("x");
				case "localNotFound" -> throw new LocalNotFoundException("x");
				case "solicitudNotFound" -> throw new SolicitudNotFoundException("x");
				case "platoNotFound" -> throw new PlatoNotFoundException("x");
				case "categoriaNotFound" -> throw new CategoriaNotFoundException("x");
				case "promocionNotFound" -> throw new PromocionNotFoundException("x");
				case "noSeEncontraronLocales" -> throw new NoSeEncontraronLocalesException("x");
				case "pedidoNotFound" -> throw new PedidoNotFoundException("x");
				case "pedidoEntregadoNotFound" -> throw new PedidoEntregadoNotFoundException("x");
				case "emailYaExiste" -> throw new EmailYaExisteException("x");
				case "ciYaExiste" -> throw new CiYaExisteException("x");
				case "rutYaExiste" -> throw new RutYaExisteException("x");
				case "solicitudYaResuelta" -> throw new SolicitudYaResueltaException("x");
				case "platoNombreDuplicado" -> throw new PlatoNombreDuplicadoException("x");
				case "categoriaNombreDuplicado" -> throw new CategoriaNombreDuplicadoException("x");
				case "dataIntegrity" -> throw new DataIntegrityViolationException("uk violada");
				case "clienteYaVerificado" -> throw new ClienteYaVerificadoException("x");
				case "codigoExpirado" -> throw new CodigoExpiradoException("x");
				case "codigoInvalido" -> throw new CodigoInvalidoException("x");
				case "usuarioNoVerificado" -> throw new UsuarioNoVerificadoException("x");
				case "pedidoNoCancelable" -> throw new PedidoNoCancelableException("x");
				case "platoNoDisponible" -> throw new PlatoNoDisponibleException("x");
				case "pagoNoAprobado" -> throw new PagoNoAprobadoException("x");
				case "pedidoEstadoInvalido" -> throw new PedidoEstadoInvalidoException("x");
				case "reclamoYaExiste" -> throw new ReclamoYaExisteException("x");
				case "favoritoYaExiste" -> throw new FavoritoYaExisteException("x");
				case "direccionInvalida" -> throw new DireccionInvalidaException("x");
				case "metodoPagoNoSoportado" -> throw new MetodoPagoNoSoportadoException("x");
				case "direccionSinCoordenadas" -> throw new DireccionSinCoordenadasException("x");
				case "imagenInvalida" -> throw new ImagenInvalidaException("x");
				case "imagenesSolicitudInvalida" -> throw new ImagenesSolicitudInvalidaException("x");
				case "promocionFechasInvalidas" -> throw new PromocionFechasInvalidasException("x");
				case "mesInvalido" -> throw new MesInvalidoException("x");
				case "favoritoNoExiste" -> throw new FavoritoNoExisteException("x");
				case "clienteYaCalifico" -> throw new ClienteYaCalificoEseLocal("x");
				case "calificacionNoPertenece" -> throw new CalificacionNoPerteneceACliente("x");
				case "reclamoNotFound" -> throw new ReclamoNotFoundException("x");
				case "reclamoNoAplicable" -> throw new ReclamoNoAplicableException("x");
				case "clienteTienePedidosActivos" -> throw new ClienteTienePedidosActivosException("x");
				case "usuarioBloqueado" -> throw new UsuarioBloqueadoException("x");
				case "localNoHabilitado" -> throw new LocalNoHabilitadoException("x");
				case "reclamoNoAutorizado" -> throw new ReclamoNoAutorizadoException("x");
				case "accessDenied" -> throw new AccessDeniedException("Solo roles autorizados");
				case "accessDeniedSinMensaje" -> throw new AccessDeniedException("   ");
				case "invalidCredentials" -> throw new InvalidCredentialsException("x");
				case "messaging" -> throw new MessagingException("x");
				case "pagoMercadoPago" -> throw new PagoMercadoPagoException("x");
				default -> throw new IllegalArgumentException("caso de prueba desconocido: " + cual);
			}
		}

		@PostMapping("/echo")
		void echo(@RequestBody Map<String, Object> body) {
		}

		@PostMapping("/validate")
		void validate(@Valid @RequestBody ProbeDto dto) {
		}
	}

	record ProbeDto(@NotBlank String nombre, @Positive int edad) {
	}
}
