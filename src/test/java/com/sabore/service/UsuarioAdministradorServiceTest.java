/*
 * Tests unitarios de UsuarioAdministradorService: listados filtrados y bloqueo de cuentas.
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
import com.sabore.usuario.Direccion;
import com.sabore.usuario.administrador.Administrador;
import com.sabore.usuario.administrador.AdministradorRepository;
import com.sabore.usuario.administrador.ClienteAdministradorResponse;
import com.sabore.usuario.administrador.FilterClienteAdministradorDTO;
import com.sabore.usuario.administrador.FilterLocalAdministradorDTO;
import com.sabore.usuario.administrador.LocalAdministradorResponse;
import com.sabore.usuario.administrador.UsuarioAdministradorService;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@SpringBootTest
@Transactional
class UsuarioAdministradorServiceTest {

	@Autowired
	private UsuarioAdministradorService usuarioAdministradorService;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private AdministradorRepository administradorRepository;

	@Test
	void bloquearUsuario_cliente_marcaEstadoBloqueado() {
		String adminEmail = persistAdministrador();
		Cliente cliente = persistCliente("Ana", true, 50f);

		var response = usuarioAdministradorService.bloquearUsuarioForAdministrador(
				adminEmail, cliente.getId(), false);

		assertThat(response).isInstanceOf(ClienteAdministradorResponse.class);
		assertThat(((ClienteAdministradorResponse) response).estado()).isEqualTo(EstadoUsuario.BLOQUEADO);
		assertThat(clienteRepository.findById(cliente.getId()).orElseThrow().getEstado())
				.isEqualTo(EstadoUsuario.BLOQUEADO);
	}

	@Test
	void desbloquearUsuario_cliente_marcaEstadoHabilitado() {
		String adminEmail = persistAdministrador();
		Cliente cliente = persistCliente("Pedro", true, 10f);
		cliente.setEstado(EstadoUsuario.BLOQUEADO);
		clienteRepository.save(cliente);

		var response = usuarioAdministradorService.desbloquearUsuarioForAdministrador(
				adminEmail, cliente.getId(), false);

		assertThat(((ClienteAdministradorResponse) response).estado()).isEqualTo(EstadoUsuario.HABILITADO);
	}

	@Test
	void bloquearUsuario_local_marcaEstadoBloqueado() {
		String adminEmail = persistAdministrador();
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);

		var response = usuarioAdministradorService.bloquearUsuarioForAdministrador(
				adminEmail, local.getId(), false);

		assertThat(response).isInstanceOf(LocalAdministradorResponse.class);
		assertThat(((LocalAdministradorResponse) response).estado()).isEqualTo(EstadoUsuario.BLOQUEADO);
	}

	@Test
	void bloquearUsuario_administrador_lanzaForbidden() {
		String adminEmail = persistAdministrador();
		Administrador otroAdmin = administradorRepository.save(new Administrador(
				"otro-admin-" + UUID.randomUUID().toString().substring(0, 8) + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy"));

		assertThatThrownBy(() -> usuarioAdministradorService.bloquearUsuarioForAdministrador(
						adminEmail, otroAdmin.getId(), false))
				.isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("administrador");
	}

	@Test
	void bloquearUsuario_inexistente_lanzaNotFound() {
		String adminEmail = persistAdministrador();

		assertThatThrownBy(() -> usuarioAdministradorService.bloquearUsuarioForAdministrador(
						adminEmail, 999999L, false))
				.isInstanceOf(UsuarioNotFoundException.class);
	}

	@Test
	void listClientes_filterEstadoYVerificado() {
		String adminEmail = persistAdministrador();
		Cliente habilitado = persistCliente("Habilitada", true, 0f);
		Cliente bloqueado = persistCliente("Bloqueada", false, 0f);
		bloqueado.setEstado(EstadoUsuario.BLOQUEADO);
		clienteRepository.save(bloqueado);

		FilterClienteAdministradorDTO filter = new FilterClienteAdministradorDTO();
		filter.setEstado(EstadoUsuario.HABILITADO);
		filter.setVerificado(true);

		var page = usuarioAdministradorService.listClientesForAdministrador(
				adminEmail,
				filter,
				PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "creadoEn")),
				false);

		assertThat(page.getContent()).extracting(ClienteAdministradorResponse::id).contains(habilitado.getId());
		assertThat(page.getContent()).extracting(ClienteAdministradorResponse::id).doesNotContain(bloqueado.getId());
	}

	@Test
	void listClientes_filterCuponRango() {
		String adminEmail = persistAdministrador();
		Cliente bajo = persistCliente("CuponBajo", true, 5f);
		persistCliente("CuponAlto", true, 100f);

		FilterClienteAdministradorDTO filter = new FilterClienteAdministradorDTO();
		filter.setCuponMin(0f);
		filter.setCuponMax(10f);

		var page = usuarioAdministradorService.listClientesForAdministrador(
				adminEmail,
				filter,
				PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "creadoEn")),
				false);

		assertThat(page.getContent()).extracting(ClienteAdministradorResponse::id).contains(bajo.getId());
		assertThat(page.getContent()).allMatch(c -> c.cupon() >= 0f && c.cupon() <= 10f);
	}

	@Test
	void listClientes_cuponMinMayorQueMax_lanzaBadRequest() {
		String adminEmail = persistAdministrador();
		FilterClienteAdministradorDTO filter = new FilterClienteAdministradorDTO();
		filter.setCuponMin(20f);
		filter.setCuponMax(10f);

		assertThatThrownBy(() -> usuarioAdministradorService.listClientesForAdministrador(
						adminEmail,
						filter,
						PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "creadoEn")),
						false))
				.isInstanceOf(ResponseStatusException.class);
	}

	@Test
	void listLocales_filterMetodoPagoYEstaHabilitado() {
		String adminEmail = persistAdministrador();
		Local habilitado = persistLocal(EstadoLocal.HABILITADO, MetodoPago.MERCADO_PAGO);
		persistLocal(EstadoLocal.BLOQUEADO, MetodoPago.EFECTIVO);

		FilterLocalAdministradorDTO filter = new FilterLocalAdministradorDTO();
		filter.setMetodoPago(MetodoPago.MERCADO_PAGO);
		filter.setEstaHabilitado(EstadoLocal.HABILITADO);

		var page = usuarioAdministradorService.listLocalesForAdministrador(
				adminEmail,
				filter,
				PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "creadoEn")),
				false);

		assertThat(page.getContent()).extracting(LocalAdministradorResponse::id).contains(habilitado.getId());
		assertThat(page.getContent()).allMatch(l -> l.estaHabilitado() == EstadoLocal.HABILITADO);
		assertThat(page.getContent()).allMatch(l -> l.metodosDePago().contains(MetodoPago.MERCADO_PAGO));
	}

	@Test
	void listClientes_filterEmailYEstado() {
		String adminEmail = persistAdministrador();
		Cliente cliente = persistCliente("UnicoNombre", true, 0f);
		cliente.setEstado(EstadoUsuario.HABILITADO);
		clienteRepository.save(cliente);

		FilterClienteAdministradorDTO filter = new FilterClienteAdministradorDTO();
		filter.setEstado(EstadoUsuario.HABILITADO);
		filter.setEmail(cliente.getEmail().substring(0, 8));

		var page = usuarioAdministradorService.listClientesForAdministrador(
				adminEmail,
				filter,
				PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "creadoEn")),
				false);

		assertThat(page.getContent()).extracting(ClienteAdministradorResponse::id).contains(cliente.getId());
	}

	@Test
	void listClientes_conTokenLocal_lanzaForbidden() {
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);

		assertThatThrownBy(() -> usuarioAdministradorService.listClientesForAdministrador(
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
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "cliente-usu-" + suffix + "@test.com";
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 1234, 501);
		Cliente cliente = new Cliente(
				email,
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				nombre,
				"Apellido",
				System.nanoTime() % 1_000_000_000L,
				direccion,
				LocalDate.of(1990, 5, 15),
				verificado);
		cliente.setCupon(cupon);
		return clienteRepository.save(cliente);
	}

	private Local persistLocal(EstadoLocal habilitado, MetodoPago metodoPago) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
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
