/*
 * Tests de ConfigUsuarioService: perfil del cliente y consultas administrativas.
 * Tests de updateCliente: ver ConfigUsuarioServiceUpdateTest.
 * Tests de bloqueo/desbloqueo: ver AdministradorServiceTest.
 */
package com.sabore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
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

import com.sabore.enums.ClienteDelLocalOrdenamiento;
import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoPago;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.MetodoPago;
import com.sabore.enums.RangoPedidos;
import com.sabore.calificacion.Calificacion;
import com.sabore.calificacion.CalificacionRepository;
import com.sabore.enums.TipoCalificacion;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.pedido.Pedido;
import com.sabore.pedido.PedidoRepository;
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
import com.sabore.usuario.local.ClienteDelLocalResponse;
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

	@Autowired
	private PedidoRepository pedidoRepository;

	@Autowired
	private CalificacionRepository calificacionRepository;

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
	void getAllClientes_incluyeCalificacionGlobalCalculada() {
		String adminEmail = persistAdministrador();
		Cliente cliente = persistCliente("Calificado", true, 0f);
		Local local1 = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);
		Local local2 = persistLocal(EstadoLocal.HABILITADO, MetodoPago.MERCADO_PAGO);
		calificacionRepository.save(new Calificacion(4, "buen cliente", local1, cliente, TipoCalificacion.LOCAL_A_CLIENTE));
		calificacionRepository.save(new Calificacion(5, "excelente", local2, cliente, TipoCalificacion.LOCAL_A_CLIENTE));

		FilterClienteAdministradorDTO filter = new FilterClienteAdministradorDTO();
		filter.setId(cliente.getId());

		Page<ClienteAdministradorResponse> page = configUsuarioService.getAll(
				adminEmail,
				filter,
				PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "creadoEn")),
				false);

		assertThat(page.getContent()).hasSize(1);
		assertThat(page.getContent().get(0).calificacionGlobal()).isEqualTo(4.5);
		assertThat(page.getContent().get(0).cantidadCalificaciones()).isEqualTo(2L);
	}

	@Test
	void getAllLocales_incluyeCalificacionGlobalCalculada() {
		String adminEmail = persistAdministrador();
		Cliente cliente = persistCliente("ClienteCal", true, 0f);
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);
		calificacionRepository.save(new Calificacion(5, "muy bueno", local, cliente, TipoCalificacion.CLIENTE_A_LOCAL));

		FilterLocalAdministradorDTO filter = new FilterLocalAdministradorDTO();
		filter.setId(local.getId());

		Page<LocalAdministradorResponse> page = configUsuarioService.getAll(
				adminEmail,
				filter,
				PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "creadoEn")),
				false);

		assertThat(page.getContent()).hasSize(1);
		assertThat(page.getContent().get(0).calificacionGlobal()).isEqualTo(5.0);
		assertThat(page.getContent().get(0).cantidadCalificaciones()).isEqualTo(1L);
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

	@Test
	void getClientesDelLocal_conTokenCliente_lanzaForbidden() {
		Cliente cliente = persistCliente("Juan", true, 0f);

		assertThatThrownBy(() -> configUsuarioService.getClientesDelLocal(
						cliente.getEmail(), null, null, null, PageRequest.of(0, 20)))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void getClientesDelLocal_soloIncluyeClientesConPedidoEntregado() {
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);
		Local otroLocal = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);
		Cliente conEntregado = persistCliente("Conentregado", true, 0f);
		Cliente soloEspera = persistCliente("Soloespera", true, 0f);
		Cliente otroLocalCliente = persistCliente("Otrolocal", true, 0f);
		persistPedido(conEntregado, local, EstadoPedido.ENTREGADO);
		persistPedido(soloEspera, local, EstadoPedido.EN_ESPERA);
		persistPedido(otroLocalCliente, otroLocal, EstadoPedido.ENTREGADO);

		Page<ClienteDelLocalResponse> page = configUsuarioService.getClientesDelLocal(
				local.getEmail(), null, null, null, PageRequest.of(0, 20));

		assertThat(page.getContent()).extracting(ClienteDelLocalResponse::clienteId)
				.containsExactly(conEntregado.getId());
		assertThat(page.getContent().get(0).cantidadPedidosEntregados()).isEqualTo(1);
	}

	@Test
	void getClientesDelLocal_filtraPorDepartamento() {
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);
		Cliente mvd = persistClienteEnDepto("Montevideana", Departamento.MONTEVIDEO);
		Cliente canelones = persistClienteEnDepto("Canaria", Departamento.CANELONES);
		persistPedido(mvd, local, EstadoPedido.ENTREGADO);
		persistPedido(canelones, local, EstadoPedido.ENTREGADO);

		Page<ClienteDelLocalResponse> page = configUsuarioService.getClientesDelLocal(
				local.getEmail(), Departamento.CANELONES, null, null, PageRequest.of(0, 20));

		assertThat(page.getContent()).extracting(ClienteDelLocalResponse::clienteId)
				.containsExactly(canelones.getId());
	}

	@Test
	void getClientesDelLocal_filtraPorRangoDeCantidad() {
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);
		Cliente pocos = persistCliente("Pocos", true, 0f);
		Cliente medios = persistCliente("Medios", true, 0f);
		Cliente muchos = persistCliente("Muchos", true, 0f);
		persistPedidosEntregados(pocos, local, 3);
		persistPedidosEntregados(medios, local, 7);
		persistPedidosEntregados(muchos, local, 21);

		Page<ClienteDelLocalResponse> hasta5 = configUsuarioService.getClientesDelLocal(
				local.getEmail(), null, RangoPedidos.HASTA_5, null, PageRequest.of(0, 20));
		assertThat(hasta5.getContent()).extracting(ClienteDelLocalResponse::clienteId)
				.containsExactly(pocos.getId());

		Page<ClienteDelLocalResponse> masDe5 = configUsuarioService.getClientesDelLocal(
				local.getEmail(), null, RangoPedidos.MAS_DE_5, null, PageRequest.of(0, 20));
		assertThat(masDe5.getContent()).extracting(ClienteDelLocalResponse::clienteId)
				.containsExactlyInAnyOrder(medios.getId(), muchos.getId());

		Page<ClienteDelLocalResponse> masDe20 = configUsuarioService.getClientesDelLocal(
				local.getEmail(), null, RangoPedidos.MAS_DE_20, null, PageRequest.of(0, 20));
		assertThat(masDe20.getContent()).extracting(ClienteDelLocalResponse::clienteId)
				.containsExactly(muchos.getId());
	}

	@Test
	void getClientesDelLocal_ordenaPorCantidadDescendente() {
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);
		Cliente pocos = persistCliente("Pocos", true, 0f);
		Cliente muchos = persistCliente("Muchos", true, 0f);
		persistPedidosEntregados(pocos, local, 2);
		persistPedidosEntregados(muchos, local, 6);

		Page<ClienteDelLocalResponse> page = configUsuarioService.getClientesDelLocal(
				local.getEmail(), null, null, ClienteDelLocalOrdenamiento.CANTIDAD_DESC, PageRequest.of(0, 20));

		assertThat(page.getContent()).extracting(ClienteDelLocalResponse::clienteId)
				.containsExactly(muchos.getId(), pocos.getId());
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

	private Cliente persistClienteEnDepto(String nombre, Departamento departamento) {
		long ci = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 90000000L + 10000000L;
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "cliente-usu-" + suffix + "@test.com";
		Direccion direccion = new Direccion(departamento, "Centro", "18 de Julio", 1234, 501);
		Cliente cliente = new Cliente(
				email,
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				nombre,
				"Apellido",
				ci,
				direccion,
				LocalDate.of(1990, 5, 15),
				true);
		return clienteRepository.save(cliente);
	}

	private void persistPedido(Cliente cliente, Local local, EstadoPedido estado) {
		Pedido pedido = new Pedido(cliente, local, MetodoPago.EFECTIVO);
		pedido.setFecha(LocalDateTime.now());
		pedido.setSubtotal(100f);
		pedido.setCostoEnvio(10f);
		pedido.setTotal(110f);
		pedido.setEstadoPedido(estado);
		pedido.setEstadoPago(EstadoPago.APROBADO);
		pedidoRepository.save(pedido);
	}

	private void persistPedidosEntregados(Cliente cliente, Local local, int cantidad) {
		for (int i = 0; i < cantidad; i++) {
			persistPedido(cliente, local, EstadoPedido.ENTREGADO);
		}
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
