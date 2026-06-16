/*
 * Controlador REST del listado administrativo de clientes (/administradores/clientes).
 */
package com.sabore.usuario.administrador;

import java.time.Instant;
import java.time.LocalDate;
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
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.Rol;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/administradores/clientes")
@Tag(
		name = "Administrador",
		description = "Endpoints bajo /administradores/** (rol ADMINISTRADOR)")
public class ClienteAdministradorController {

	private final UsuarioAdministradorService usuarioAdministradorService;

	public ClienteAdministradorController(UsuarioAdministradorService usuarioAdministradorService) {
		this.usuarioAdministradorService = usuarioAdministradorService;
	}

	@GetMapping
	@AutorizadoPara(Rol.ADMINISTRADOR)
	@Operation(
			summary = "Listar clientes",
			description = "Devuelve clientes paginados con filtros opcionales combinados con AND. "
					+ "Cada ítem incluye fotoDataUri embebida salvo incluirFoto=false. Requiere JWT de administrador.")
	public Page<ClienteAdministradorResponse> listClientes(
			Authentication authentication,
			@RequestParam(required = false) Long id,
			@RequestParam(required = false) String email,
			@RequestParam(required = false) EstadoUsuario estado,
			@RequestParam(required = false) Boolean verificado,
			@RequestParam(required = false) String nombre,
			@RequestParam(required = false) String apellido,
			@RequestParam(required = false) Long ci,
			@RequestParam(required = false) Float cuponMin,
			@RequestParam(required = false) Float cuponMax,
			@RequestParam(required = false) Departamento departamento,
			@RequestParam(required = false) String localidad,
			@RequestParam(required = false) String calle,
			@RequestParam(required = false) Integer numero,
			@RequestParam(required = false) Integer apto,
			@RequestParam(required = false) String fechaNacimientoDesde,
			@RequestParam(required = false) String fechaNacimientoHasta,
			@RequestParam(required = false) String creadoEnDesde,
			@RequestParam(required = false) String creadoEnHasta,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(defaultValue = "true") boolean incluirFoto) {

		FilterClienteAdministradorDTO filter = new FilterClienteAdministradorDTO();
		filter.setId(id);
		filter.setEmail(email);
		filter.setEstado(estado);
		filter.setVerificado(verificado);
		filter.setNombre(nombre);
		filter.setApellido(apellido);
		filter.setCi(ci);
		filter.setCuponMin(cuponMin);
		filter.setCuponMax(cuponMax);
		filter.setDepartamento(departamento);
		filter.setLocalidad(localidad);
		filter.setCalle(calle);
		filter.setNumero(numero);
		filter.setApto(apto);
		filter.setFechaNacimientoDesde(parseFecha(fechaNacimientoDesde));
		filter.setFechaNacimientoHasta(parseFecha(fechaNacimientoHasta));
		filter.setCreadoEnDesde(parseInstant(creadoEnDesde));
		filter.setCreadoEnHasta(parseInstant(creadoEnHasta));

		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "creadoEn"));
		return usuarioAdministradorService.listClientesForAdministrador(
				authentication.getName(), filter, pageable, incluirFoto);
	}

	private static LocalDate parseFecha(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return LocalDate.parse(value, JacksonConfig.FECHA_API);
	}

	private static Instant parseInstant(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		LocalDateTime dateTime = LocalDateTime.parse(value, JacksonConfig.FECHA_HORA_API);
		return dateTime.toInstant(ZoneOffset.UTC);
	}
}
