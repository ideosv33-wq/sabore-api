/*
 * Controlador REST del listado administrativo de locales (/administradores/locales).
 */
package com.sabore.usuario.administrador;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.config.JacksonConfig;
import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.MetodoPago;
import com.sabore.enums.Rol;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/administradores/locales")
@Tag(
		name = "Administrador",
		description = "Endpoints bajo /administradores/** (rol ADMINISTRADOR)")
public class LocalAdministradorController {

	private final UsuarioAdministradorService usuarioAdministradorService;

	public LocalAdministradorController(UsuarioAdministradorService usuarioAdministradorService) {
		this.usuarioAdministradorService = usuarioAdministradorService;
	}

	@GetMapping
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Listar locales",
			description = "Devuelve locales paginados con filtros opcionales combinados con AND. "
					+ "Cada ítem incluye fotoDataUri embebida salvo incluirFoto=false. Requiere JWT de administrador.")
	public Page<LocalAdministradorResponse> listLocales(
			Authentication authentication,
			@RequestParam(required = false) Long id,
			@RequestParam(required = false) String email,
			@RequestParam(required = false) EstadoUsuario estado,
			@RequestParam(required = false) EstadoLocal estaHabilitado,
			@RequestParam(required = false) DisponibilidadLocal estaDisponible,
			@RequestParam(required = false) String nombre,
			@RequestParam(required = false) String razonSocial,
			@RequestParam(required = false) String rut,
			@RequestParam(required = false) String nombreBanco,
			@RequestParam(required = false) String cuentaBancaria,
			@RequestParam(required = false) MetodoPago metodoPago,
			@RequestParam(required = false) Integer calificacionMin,
			@RequestParam(required = false) Integer calificacionMax,
			@RequestParam(required = false) Float comisionMin,
			@RequestParam(required = false) Float comisionMax,
			@RequestParam(required = false) Integer rangoKMMin,
			@RequestParam(required = false) Integer rangoKMMax,
			@RequestParam(required = false) Float precioKMMin,
			@RequestParam(required = false) Float precioKMMax,
			@RequestParam(required = false) Departamento departamento,
			@RequestParam(required = false) String localidad,
			@RequestParam(required = false) String calle,
			@RequestParam(required = false) Integer numero,
			@RequestParam(required = false) Integer apto,
			@RequestParam(required = false) String creadoEnDesde,
			@RequestParam(required = false) String creadoEnHasta,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(defaultValue = "true") boolean incluirFoto) {

		FilterLocalAdministradorDTO filter = new FilterLocalAdministradorDTO();
		filter.setId(id);
		filter.setEmail(email);
		filter.setEstado(estado);
		filter.setEstaHabilitado(estaHabilitado);
		filter.setEstaDisponible(estaDisponible);
		filter.setNombre(nombre);
		filter.setRazonSocial(razonSocial);
		filter.setRut(rut);
		filter.setNombreBanco(nombreBanco);
		filter.setCuentaBancaria(cuentaBancaria);
		filter.setMetodoPago(metodoPago);
		filter.setCalificacionMin(calificacionMin);
		filter.setCalificacionMax(calificacionMax);
		filter.setComisionMin(comisionMin);
		filter.setComisionMax(comisionMax);
		filter.setRangoKMMin(rangoKMMin);
		filter.setRangoKMMax(rangoKMMax);
		filter.setPrecioKMMin(precioKMMin);
		filter.setPrecioKMMax(precioKMMax);
		filter.setDepartamento(departamento);
		filter.setLocalidad(localidad);
		filter.setCalle(calle);
		filter.setNumero(numero);
		filter.setApto(apto);
		filter.setCreadoEnDesde(parseInstant(creadoEnDesde));
		filter.setCreadoEnHasta(parseInstant(creadoEnHasta));

		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "creadoEn"));
		return usuarioAdministradorService.listLocalesForAdministrador(
				authentication.getName(), filter, pageable, incluirFoto);
	}

	private static Instant parseInstant(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		LocalDateTime dateTime = LocalDateTime.parse(value, JacksonConfig.FECHA_HORA_API);
		return dateTime.toInstant(ZoneOffset.UTC);
	}
}
