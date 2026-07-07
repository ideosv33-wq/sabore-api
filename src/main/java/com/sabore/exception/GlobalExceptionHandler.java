/*
 * Manejador global de excepciones REST: traduce errores de dominio, validación y seguridad a Problem Details (RFC 7807).
 */
package com.sabore.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.sabore.exception.CategoriaNotFoundException;
import com.sabore.exception.CategoriaNombreDuplicadoException;
import com.sabore.exception.CiYaExisteException;
import com.sabore.exception.EmailYaExisteException;
import com.sabore.exception.ImagenInvalidaException;
import com.sabore.exception.ImagenesSolicitudInvalidaException;
import com.sabore.exception.InvalidCredentialsException;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.MesInvalidoException;
import com.sabore.exception.PlatoNombreDuplicadoException;
import com.sabore.exception.PlatoNotFoundException;
import com.sabore.exception.PromocionFechasInvalidasException;
import com.sabore.exception.PromocionNotFoundException;
import com.sabore.exception.RutYaExisteException;
import com.sabore.exception.SolicitudNotFoundException;
import com.sabore.exception.SolicitudYaResueltaException;
import com.sabore.exception.UsuarioBloqueadoException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.exception.ClienteYaVerificadoException;
import com.sabore.exception.PedidoNoCancelableException;
import jakarta.mail.MessagingException;
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler(UsuarioNotFoundException.class)
	ResponseEntity<ProblemDetail> handleUsuarioNotFound(UsuarioNotFoundException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		pd.setTitle("Usuario no encontrado");
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(pd);
	}

	@ExceptionHandler(LocalNotFoundException.class)
	ResponseEntity<ProblemDetail> handleLocalNotFound(LocalNotFoundException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		pd.setTitle("Local no encontrado");
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(pd);
	}


	@ExceptionHandler(EmailYaExisteException.class)
	ResponseEntity<ProblemDetail> handleEmailYaExiste(EmailYaExisteException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("El email ya existe");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}

	@ExceptionHandler(DireccionInvalidaException.class)
	ResponseEntity<ProblemDetail> handleDireccionInvalida(DireccionInvalidaException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
		pd.setTitle("Dirección inválida");
		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(pd);
	}

	@ExceptionHandler(CiYaExisteException.class)
	ResponseEntity<ProblemDetail> handleCiYaExiste(CiYaExisteException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("La cédula ya existe");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}

	@ExceptionHandler(ImagenInvalidaException.class)
	ResponseEntity<ProblemDetail> handleImagenInvalida(ImagenInvalidaException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
		pd.setTitle("Imagen inválida");
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(pd);
	}

	@ExceptionHandler(ImagenesSolicitudInvalidaException.class)
	ResponseEntity<ProblemDetail> handleImagenesSolicitudInvalida(ImagenesSolicitudInvalidaException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
		pd.setTitle("Imágenes de solicitud inválidas");
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(pd);
	}

	@ExceptionHandler(RutYaExisteException.class)
	ResponseEntity<ProblemDetail> handleRutYaExiste(RutYaExisteException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("El RUT ya existe");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}

	@ExceptionHandler(SolicitudNotFoundException.class)
	ResponseEntity<ProblemDetail> handleSolicitudNotFound(SolicitudNotFoundException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		pd.setTitle("Solicitud no encontrada");
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(pd);
	}

	@ExceptionHandler(SolicitudYaResueltaException.class)
	ResponseEntity<ProblemDetail> handleSolicitudYaResuelta(SolicitudYaResueltaException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("Solicitud ya resuelta");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}

	@ExceptionHandler(LocalNoHabilitadoException.class)
	ResponseEntity<ProblemDetail> handleLocalNoHabilitado(LocalNoHabilitadoException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
		pd.setTitle("Local no habilitado");
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(pd);
	}

	@ExceptionHandler(PlatoNotFoundException.class)
	ResponseEntity<ProblemDetail> handlePlatoNotFound(PlatoNotFoundException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		pd.setTitle("Plato no encontrado");
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(pd);
	}

	@ExceptionHandler(PlatoNombreDuplicadoException.class)
	ResponseEntity<ProblemDetail> handlePlatoNombreDuplicado(PlatoNombreDuplicadoException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("Nombre de plato duplicado");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}

	@ExceptionHandler(CategoriaNotFoundException.class)
	ResponseEntity<ProblemDetail> handleCategoriaNotFound(CategoriaNotFoundException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		pd.setTitle("Categoría no encontrada");
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(pd);
	}

	@ExceptionHandler(CategoriaNombreDuplicadoException.class)
	ResponseEntity<ProblemDetail> handleCategoriaNombreDuplicado(CategoriaNombreDuplicadoException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("Nombre de categoría duplicado");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}

	@ExceptionHandler(PromocionNotFoundException.class)
	ResponseEntity<ProblemDetail> handlePromocionNotFound(PromocionNotFoundException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		pd.setTitle("Promoción no encontrada");
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(pd);
	}

	@ExceptionHandler(PromocionFechasInvalidasException.class)
	ResponseEntity<ProblemDetail> handlePromocionFechasInvalidas(PromocionFechasInvalidasException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
		pd.setTitle("Fechas de promoción inválidas");
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(pd);
	}

	@ExceptionHandler(MesInvalidoException.class)
	ResponseEntity<ProblemDetail> handleMesInvalido(MesInvalidoException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
		pd.setTitle("Mes inválido");
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(pd);
	}

	@ExceptionHandler(InvalidCredentialsException.class)
	ResponseEntity<ProblemDetail> handleInvalidCredentials(InvalidCredentialsException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
		pd.setTitle("Credenciales inválidas");
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(pd);
	}

	@ExceptionHandler(UsuarioBloqueadoException.class)
	ResponseEntity<ProblemDetail> handleUsuarioBloqueado(UsuarioBloqueadoException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
		pd.setTitle("Cuenta bloqueada");
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(pd);
	}

	@ExceptionHandler(ReclamoNoAutorizadoException.class)
	ResponseEntity<ProblemDetail> handleReclamoNoAutorizado(ReclamoNoAutorizadoException e) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, e.getMessage());
		pd.setTitle("El local no tiene acceso a este reclamo");
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(pd);
	}

	@ExceptionHandler(TokenFcmInvalidoException.class)
	ResponseEntity<ProblemDetail> handleTokenFcmInvalido(TokenFcmInvalidoException e) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
		pd.setTitle("Token de notificaciones inválido");
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(pd);
	}

	@ExceptionHandler(AccessDeniedException.class)
	ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException ex) {
		String detail = ex.getMessage() != null && !ex.getMessage().isBlank()
				? ex.getMessage()
				: "Acceso denegado";
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, detail);
		pd.setTitle("Prohibido");
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(pd);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<ProblemDetail> handleDataIntegrity(DataIntegrityViolationException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(
				HttpStatus.CONFLICT,
				"Se ha violado una restricción de datos (p. ej. clave duplicada).");
		pd.setTitle("Conflicto");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}

	@ExceptionHandler(ClienteYaVerificadoException.class)
	ResponseEntity<ProblemDetail> handleClienteYaVerificado(ClienteYaVerificadoException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("Cliente ya se encuentra verificado");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}

	@ExceptionHandler(MessagingException.class)
	ResponseEntity<ProblemDetail> handleMessaging(MessagingException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Error al enviar el mail");
		pd.setTitle("Error de correo");
		return ResponseEntity.internalServerError().body(pd);
	}

	@ExceptionHandler(CodigoExpiradoException.class)
	ResponseEntity<ProblemDetail> handleCodigoExpirado(CodigoExpiradoException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("El código esta expirado");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}

	@ExceptionHandler(CodigoInvalidoException.class)
	ResponseEntity<ProblemDetail> handleCodigoExpirado(CodigoInvalidoException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("El código no es valido");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}

	@ExceptionHandler(UsuarioNoVerificadoException.class)
	ResponseEntity<ProblemDetail> handleUsuarioNoVerificado(UsuarioNoVerificadoException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("El cliente no está verificado");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}
	@ExceptionHandler(NoSeEncontraronLocalesException.class)
	ResponseEntity<ProblemDetail> handleNoSeEncontraronLocales(NoSeEncontraronLocalesException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		pd.setTitle("No se encontraron locales");
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(pd);
	}

	@ExceptionHandler(PedidoNotFoundException.class)
	ResponseEntity<ProblemDetail> handlePedidoNotFound(PedidoNotFoundException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		pd.setTitle("Pedido no encontrado");
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(pd);
	}

	@ExceptionHandler(PedidoNoCancelableException.class)
	ResponseEntity<ProblemDetail> handlePedidoNoCancelable(PedidoNoCancelableException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("Pedido no cancelable");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}

	@ExceptionHandler(PlatoNoDisponibleException.class)
	ResponseEntity<ProblemDetail> handlePlatoNoDisponible(PlatoNoDisponibleException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("Plato no disponible");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}

	@ExceptionHandler(MetodoPagoNoSoportadoException.class)
	ResponseEntity<ProblemDetail> handleMetodoPagoNoSoportado(MetodoPagoNoSoportadoException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
		pd.setTitle("Método de pago no soportado");
		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(pd);
	}

	@ExceptionHandler(DireccionSinCoordenadasException.class)
	ResponseEntity<ProblemDetail> handleDireccionSinCoordenadas(DireccionSinCoordenadasException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
		pd.setTitle("Dirección sin coordenadas");
		return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(pd);
	}

	@ExceptionHandler(PagoMercadoPagoException.class)
	ResponseEntity<ProblemDetail> handlePagoMercadoPago(PagoMercadoPagoException ex) {
		// No se exponen detalles internos de Mercado Pago al usuario (flujo "Error al realizar pago").
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, ex.getMessage());
		pd.setTitle("Error al realizar pago");
		return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(pd);
	}

	@ExceptionHandler(FavoritoYaExisteException.class)
	ResponseEntity<ProblemDetail> handleFavoritoYaExisteException(FavoritoYaExisteException e) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
		pd.setTitle("El plato ya existe como favorito");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}

	@ExceptionHandler(FavoritoNoExisteException.class)
	ResponseEntity<ProblemDetail> handleFavoritoNoExisteException(FavoritoNoExisteException e) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
		pd.setTitle("El plato no existe como favorito");
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(pd);
	}

	@ExceptionHandler(ClienteYaCalificoEseLocal.class)
	ResponseEntity<ProblemDetail> handleClienteYaCalificoEseLocal(ClienteYaCalificoEseLocal ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
		pd.setTitle("Cliente ya calificó ese local");
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(pd);
	}

	@ExceptionHandler(CalificacionNoPerteneceACliente.class)
	ResponseEntity<ProblemDetail> handleCalificacionNoPerteneceACliente(CalificacionNoPerteneceACliente ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
		pd.setTitle("Calificacion no le pertenece al cliente");
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(pd);
	}

	@ExceptionHandler(PedidoEntregadoNotFoundException.class)
	ResponseEntity<ProblemDetail> handlePedidoEntregadoNotFound(PedidoEntregadoNotFoundException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		pd.setTitle("No se encontro un pedido con estado entregado");
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(pd);
	}

	@ExceptionHandler(PagoNoAprobadoException.class)
	ResponseEntity<ProblemDetail> handlePagoNoAprobadoException(PagoNoAprobadoException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("El pago del pedido no fue aprobado aun.");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}

	@ExceptionHandler(PedidoEstadoInvalidoException.class)
	ResponseEntity<ProblemDetail> handlePedidoEstadoInvalidoException(PedidoEstadoInvalidoException ex) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		pd.setTitle("El estado del pedido es invalido.");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}
	@ExceptionHandler(ReclamoYaExisteException.class)
	ResponseEntity<ProblemDetail> handleReclamoYaExisteException (ReclamoYaExisteException e){
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
		pd.setTitle("No puede existir otro reclamo para este pedido y cliente");
		return ResponseEntity.status(HttpStatus.CONFLICT).body(pd);
	}

	@ExceptionHandler(ReclamoNotFoundException.class)
	ResponseEntity<ProblemDetail> handleReclamoNotFoundException (ReclamoNotFoundException e){
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
		pd.setTitle("El reclamo no existe");
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(pd);
	}

	@ExceptionHandler(ReclamoNoAplicableException.class)
	ResponseEntity<ProblemDetail> handleReclamoNoAplicableException (ReclamoNoAplicableException e){
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
		pd.setTitle("No se puede añadir a un reclamo a un pedido no completado");
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(pd);
	}

	@ExceptionHandler(ClienteTienePedidosActivosException.class)
	ResponseEntity<ProblemDetail> handleClienteTienePedidosActivosException (ClienteTienePedidosActivosException e){
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
		pd.setTitle("El cliente tiene pedidos activos en este momento.");
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(pd);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(
			HttpMessageNotReadableException ex,
			HttpHeaders headers,
			HttpStatusCode status,
			WebRequest request) {

		String detail =
				"No se pudo leer el cuerpo JSON. Las fechas deben usar el formato dd/MM/yyyy (p. ej. 01/06/2026).";
		Throwable cause = ex.getMostSpecificCause();
		if (cause != null && cause.getMessage() != null && !cause.getMessage().isBlank()) {
			detail = detail + " Detalle: " + cause.getMessage();
		}

		ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
		problemDetail.setTitle("Cuerpo de solicitud inválido");
		problemDetail.setProperty("formatoFecha", "dd/MM/yyyy");

		return handleExceptionInternal(ex, problemDetail, headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(
			MethodArgumentNotValidException ex,
			HttpHeaders headers,
			HttpStatusCode status,
			WebRequest request) {

		Map<String, String> errors = new LinkedHashMap<>();
		for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
			errors.put(fe.getField(), fe.getDefaultMessage());
		}

		ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
				HttpStatus.BAD_REQUEST,
				"Uno o más campos no son válidos.");
		problemDetail.setTitle("Validación fallida");
		problemDetail.setProperty("errors", errors);

		return handleExceptionInternal(ex, problemDetail, headers, status, request);
	}
}
