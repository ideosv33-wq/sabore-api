/*
 * Tests de ConfigUsuarioService: perfil del cliente y consultas administrativas.
 * Tests de updateCliente: ver ConfigUsuarioServiceUpdateTest.
 * Tests de bloqueo/desbloqueo: ver AdministradorServiceTest.
 */
package com.sabore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.MetodoPago;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.usuario.ConfigUsuarioService;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.administrador.Administrador;
import com.sabore.usuario.administrador.AdministradorRepository;
import com.sabore.usuario.administrador.ClienteAdministradorResponse;
import com.sabore.usuario.administrador.FilterClienteAdministradorDTO;
import com.sabore.usuario.administrador.FilterLocalAdministradorDTO;
import com.sabore.usuario.administrador.LocalAdministradorResponse;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.cliente.ClienteResponse;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@SpringBootTest
@Transactional
class ConfigUsuarioServiceTest {

	@Autowired
	private ConfigUsuarioService configUsuarioService;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private AdministradorRepository administradorRepository;

	@Test
	void getClienteProfileForOwner_devuelveCupon() {
		Cliente cliente = persistCliente("Juan", true, 0f);
		cliente.setCupon(75f);
		clienteRepository.save(cliente);

		ClienteResponse response = configUsuarioService.getClienteProfileForOwner(cliente.getEmail());

		assertThat(response.cupon()).isEqualTo(75f);
		assertThat(response.email()).isEqualTo(cliente.getEmail());
	}

	@Test
	void getClienteProfileForOwner_emailDeLocal_lanzaForbidden() {
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);

		assertThatThrownBy(() -> configUsuarioService.getClienteProfileForOwner(local.getEmail()))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void getClienteProfileForOwner_emailInexistente_lanzaNotFound() {
		assertThatThrownBy(() -> configUsuarioService.getClienteProfileForOwner("noexiste@test.com"))
				.isInstanceOf(UsuarioNotFoundException.class);
	}

	@Test
	void getAllClientes_filterEstadoYVerificado() {
		String adminEmail = persistAdministrador();
		Cliente habilitado = persistCliente("Habilitada", true, 0f);
		Cliente bloqueado = persistCliente("Bloqueada", false, 0f);
		bloqueado.setEstado(EstadoUsuario.BLOQUEADO);
		clienteRepository.save(bloqueado);

		FilterClienteAdministradorDTO filter = new FilterClienteAdministradorDTO();
		filter.setEstado(EstadoUsuario.HABILITADO);
		filter.setVerificado(true);

		Page<ClienteAdministradorResponse> page = configUsuarioService.getAll(
				adminEmail,
				filter,
				PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "creadoEn")),
				false);

		assertThat(page.getContent()).extracting(ClienteAdministradorResponse::id).contains(habilitado.getId());
		assertThat(page.getContent()).extracting(ClienteAdministradorResponse::id).doesNotContain(bloqueado.getId());
	}

	@Test
	void getAllClientes_filterCuponRango() {
		String adminEmail = persistAdministrador();
		Cliente bajo = persistCliente("CuponBajo", true, 5f);
		persistCliente("CuponAlto", true, 100f);

		FilterClienteAdministradorDTO filter = new FilterClienteAdministradorDTO();
		filter.setCuponMin(0f);
		filter.setCuponMax(10f);

		Page<ClienteAdministradorResponse> page = configUsuarioService.getAll(
				adminEmail,
				filter,
				PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "creadoEn")),
				false);

		assertThat(page.getContent()).extracting(ClienteAdministradorResponse::id).contains(bajo.getId());
		assertThat(page.getContent()).allMatch(c -> c.cupon() >= 0f && c.cupon() <= 10f);
	}

	@Test
	void getAllClientes_cuponMinMayorQueMax_lanzaBadRequest() {
		String adminEmail = persistAdministrador();
		FilterClienteAdministradorDTO filter = new FilterClienteAdministradorDTO();
		filter.setCuponMin(20f);
		filter.setCuponMax(10f);

		assertThatThrownBy(() -> configUsuarioService.getAll(
						adminEmail,
						filter,
						PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "creadoEn")),
						false))
				.isInstanceOf(ResponseStatusException.class);
	}

	@Test
	void getAllLocales_filterMetodoPagoYEstaHabilitado() {
		String adminEmail = persistAdministrador();
		Local habilitado = persistLocal(EstadoLocal.HABILITADO, MetodoPago.MERCADO_PAGO);
		persistLocal(EstadoLocal.BLOQUEADO, MetodoPago.EFECTIVO);

		FilterLocalAdministradorDTO filter = new FilterLocalAdministradorDTO();
		filter.setMetodoPago(MetodoPago.MERCADO_PAGO);
		filter.setEstaHabilitado(EstadoLocal.HABILITADO);

		Page<LocalAdministradorResponse> page = configUsuarioService.getAll(
				adminEmail,
				filter,
				PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "creadoEn")),
				false);

		assertThat(page.getContent()).extracting(LocalAdministradorResponse::id).contains(habilitado.getId());
		assertThat(page.getContent()).allMatch(l -> l.estaHabilitado() == EstadoLocal.HABILITADO);
		assertThat(page.getContent()).allMatch(l -> l.metodosDePago().contains(MetodoPago.MERCADO_PAGO));
	}

	@Test
	void getAllClientes_filterEmailYEstado() {
		String adminEmail = persistAdministrador();
		Cliente cliente = persistCliente("UnicoNombre", true, 0f);
		cliente.setEstado(EstadoUsuario.HABILITADO);
		clienteRepository.save(cliente);

		FilterClienteAdministradorDTO filter = new FilterClienteAdministradorDTO();
		filter.setEstado(EstadoUsuario.HABILITADO);
		filter.setEmail(cliente.getEmail().substring(0, 8));

		Page<ClienteAdministradorResponse> page = configUsuarioService.getAll(
				adminEmail,
				filter,
				PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "creadoEn")),
				false);

		assertThat(page.getContent()).extracting(ClienteAdministradorResponse::id).contains(cliente.getId());
	}

	@Test
	void getAllClientes_conTokenLocal_lanzaForbidden() {
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);

		assertThatThrownBy(() -> configUsuarioService.getAll(
						local.getEmail(),
						new FilterClienteAdministradorDTO(),
						PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "creadoEn")),
						false))
				.isInstanceOf(AccessDeniedException.class);
	}

	private String persistAdministrador() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "admin-usu-" + suffix + "@test.com";
		administradorRepository.save(new Administrador(
				email, "$2a$10$dummyhashdummyhashdummyhashdummyhashdummy"));
		return email;
	}

	private Cliente persistCliente(String nombre, boolean verificado, float cupon) {
		long ci = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 90000000L + 10000000L;
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "cliente-usu-" + suffix + "@test.com";
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 1234, 501);
		Cliente cliente = new Cliente(
				email,
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				nombre,
				"Apellido",
				ci,
				direccion,
				LocalDate.of(1990, 5, 15),
				verificado);
		cliente.setCupon(cupon);
		return clienteRepository.save(cliente);
	}

	private Local persistLocal(EstadoLocal habilitado, MetodoPago metodoPago) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1000000000000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		Local local = new Local(
				"local-usu-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"LocalUsu",
				direccion,
				"Razon Social Usu",
				rut,
				"BROU",
				"87654321",
				Set.of(metodoPago),
				5,
				10f);
		local.setEstaHabilitado(habilitado);
		local.setEstaDisponible(DisponibilidadLocal.DISPONIBLE);
		return localRepository.save(local);
	}

}
