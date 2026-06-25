/*
 * Tests de AdministradorService: bloqueo/desbloqueo de Clientes y Locales,
 * incluyendo cascade de platos/pedidos y reintegro de cupones al bloquear Locales.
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoPago;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.MetodoPago;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.pedido.Pedido;
import com.sabore.pedido.PedidoRepository;
import com.sabore.plato.Plato;
import com.sabore.plato.PlatoRepository;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.administrador.Administrador;
import com.sabore.usuario.administrador.AdministradorRepository;
import com.sabore.usuario.administrador.AdministradorService;
import com.sabore.usuario.administrador.ClienteAdministradorResponse;
import com.sabore.usuario.administrador.LocalAdministradorResponse;
import com.sabore.usuario.administrador.UsuarioAdministradorItemResponse;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@SpringBootTest
@Transactional
class AdministradorServiceTest {

	@Autowired
	private AdministradorService administradorService;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private AdministradorRepository administradorRepository;

	@Autowired
	private PedidoRepository pedidoRepository;

	@Autowired
	private PlatoRepository platoRepository;

	@Test
	void blockUsuario_cliente_marcaEstadoBloqueado() {
		String adminEmail = persistAdministrador();
		Cliente cliente = persistCliente("Ana", true, 50f);

		UsuarioAdministradorItemResponse response = administradorService.blockUsuario(adminEmail, cliente.getId(), false);

		assertThat(response).isInstanceOf(ClienteAdministradorResponse.class);
		assertThat(((ClienteAdministradorResponse) response).estado()).isEqualTo(EstadoUsuario.BLOQUEADO);
		assertThat(clienteRepository.findById(cliente.getId()).orElseThrow().getEstado())
				.isEqualTo(EstadoUsuario.BLOQUEADO);
	}

	@Test
	void unblockUsuario_cliente_marcaEstadoHabilitado() {
		String adminEmail = persistAdministrador();
		Cliente cliente = persistCliente("Pedro", true, 10f);
		cliente.setEstado(EstadoUsuario.BLOQUEADO);
		clienteRepository.save(cliente);

		UsuarioAdministradorItemResponse response = administradorService.unblockUsuario(adminEmail, cliente.getId(), false);

		assertThat(((ClienteAdministradorResponse) response).estado()).isEqualTo(EstadoUsuario.HABILITADO);
	}

	@Test
	void blockUsuario_local_marcaEstadoBloqueado() {
		String adminEmail = persistAdministrador();
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);

		UsuarioAdministradorItemResponse response = administradorService.blockUsuario(adminEmail, local.getId(), false);

		assertThat(response).isInstanceOf(LocalAdministradorResponse.class);
		assertThat(((LocalAdministradorResponse) response).estado()).isEqualTo(EstadoUsuario.BLOQUEADO);
	}

	@Test
	void blockUsuario_local_cascadeDisponibilidadPlatosYPedidos() {
		String adminEmail = persistAdministrador();
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);
		Cliente cliente = persistCliente("Comprador", true, 0f);

		Plato platoDisponible = persistPlato(local, "Disponible", true);
		Plato platoNoDisponible = persistPlato(local, "NoDisponible", false);

		Pedido enEspera = persistPedido(cliente, local, EstadoPedido.EN_ESPERA, 110f);

		Pedido enPreparacion = persistPedido(cliente, local, EstadoPedido.ENVIADO, 110f);

		Pedido enEspera2 = persistPedido(cliente, local, EstadoPedido.EN_ESPERA, 110f);

		Pedido entregado = persistPedido(cliente, local, EstadoPedido.ENTREGADO, 110f);

		administradorService.blockUsuario(adminEmail, local.getId(), false);

		Local localActualizado = localRepository.findById(local.getId()).orElseThrow();
		assertThat(localActualizado.getEstaDisponible()).isEqualTo(DisponibilidadLocal.NO_DISPONIBLE);
		assertThat(platoRepository.findById(platoDisponible.getId()).orElseThrow().isEstaDisponible()).isFalse();
		assertThat(platoRepository.findById(platoNoDisponible.getId()).orElseThrow().isEstaDisponible()).isFalse();
		assertThat(pedidoRepository.findById(enEspera.getId()).orElseThrow().getEstadoPedido())
				.isEqualTo(EstadoPedido.RECHAZADO);
		assertThat(pedidoRepository.findById(enEspera2.getId()).orElseThrow().getEstadoPedido())
				.isEqualTo(EstadoPedido.RECHAZADO);
		assertThat(pedidoRepository.findById(entregado.getId()).orElseThrow().getEstadoPedido())
				.isEqualTo(EstadoPedido.ENTREGADO);
	}

	@Test
	void blockUsuario_local_reintegraCuponesAClientes() {
		String adminEmail = persistAdministrador();
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);
		Cliente cliente = persistCliente("Afectado", true, 10f);

		persistPedido(cliente, local, EstadoPedido.EN_ESPERA, 100f);

		persistPedido(cliente, local, EstadoPedido.ENVIADO, 50f);

		persistPedido(cliente, local, EstadoPedido.ENTREGADO, 50f);

		persistPedido(cliente, local, EstadoPedido.ENTREGADO, 200f);

		administradorService.blockUsuario(adminEmail, local.getId(), false);

		Cliente clienteActualizado = clienteRepository.findById(cliente.getId()).orElseThrow();
		assertThat(clienteActualizado.getCupon()).isEqualTo(10f + 100f);
	}

	@Test
	void blockUsuario_local_reintegraCuponesAMultiplesClientes() {
		String adminEmail = persistAdministrador();
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);
		Cliente clienteA = persistCliente("ClienteA", true, 0f);
		Cliente clienteB = persistCliente("ClienteB", true, 20f);

		persistPedido(clienteA, local, EstadoPedido.EN_ESPERA, 80f);
		persistPedido(clienteB, local, EstadoPedido.EN_ESPERA, 60f);

		administradorService.blockUsuario(adminEmail, local.getId(), false);

		assertThat(clienteRepository.findById(clienteA.getId()).orElseThrow().getCupon()).isEqualTo(80f);
		assertThat(clienteRepository.findById(clienteB.getId()).orElseThrow().getCupon()).isEqualTo(20f + 60f);
	}

	@Test
	void blockUsuario_cliente_rechazaPedidosActivos() {
		String adminEmail = persistAdministrador();
		Cliente cliente = persistCliente("CompradorActivo", true, 0f);
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);

		Pedido enEspera = persistPedido(cliente, local, EstadoPedido.EN_ESPERA, 110f);

		Pedido enPreparacion = persistPedido(cliente, local, EstadoPedido.ENVIADO, 110f);

		Pedido enEspera2 = persistPedido(cliente, local, EstadoPedido.EN_ESPERA, 110f);

		Pedido entregado = persistPedido(cliente, local, EstadoPedido.ENTREGADO, 110f);
		Pedido rechazado = persistPedido(cliente, local, EstadoPedido.RECHAZADO, 110f);

		administradorService.blockUsuario(adminEmail, cliente.getId(), false);

		assertThat(pedidoRepository.findById(enEspera.getId()).orElseThrow().getEstadoPedido())
				.isEqualTo(EstadoPedido.RECHAZADO);
		assertThat(pedidoRepository.findById(enEspera2.getId()).orElseThrow().getEstadoPedido())
				.isEqualTo(EstadoPedido.RECHAZADO);
		assertThat(pedidoRepository.findById(entregado.getId()).orElseThrow().getEstadoPedido())
				.isEqualTo(EstadoPedido.ENTREGADO);
		assertThat(pedidoRepository.findById(rechazado.getId()).orElseThrow().getEstadoPedido())
				.isEqualTo(EstadoPedido.RECHAZADO);
	}

	@Test
	void blockUsuario_administrador_lanzaForbidden() {
		String adminEmail = persistAdministrador();
		Administrador otroAdmin = administradorRepository.save(new Administrador(
				"otro-admin-" + UUID.randomUUID().toString().substring(0, 8) + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy"));

		assertThatThrownBy(() -> administradorService.blockUsuario(adminEmail, otroAdmin.getId(), false))
				.isInstanceOf(AccessDeniedException.class)
				.hasMessageContaining("administrador");
	}

	@Test
	void blockUsuario_inexistente_lanzaNotFound() {
		String adminEmail = persistAdministrador();

		assertThatThrownBy(() -> administradorService.blockUsuario(adminEmail, 999999L, false))
				.isInstanceOf(UsuarioNotFoundException.class);
	}

	// ── Helpers ────────────────────────────────────────────────

	private String persistAdministrador() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "admin-adm-" + suffix + "@test.com";
		administradorRepository.save(new Administrador(
				email, "$2a$10$dummyhashdummyhashdummyhashdummyhashdummy"));
		return email;
	}

	private Cliente persistCliente(String nombre, boolean verificado, float cupon) {
		long ci = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 90000000L + 10000000L;
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "cliente-adm-" + suffix + "@test.com";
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
				"local-adm-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"LocalAdm",
				direccion,
				"Razon Social Adm",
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

	private Plato persistPlato(Local local, String nombre, boolean disponible) {
		Plato plato = new Plato(local, nombre, "Desc " + nombre, 100f);
		plato.setEstaDisponible(disponible);
		return platoRepository.save(plato);
	}

	private Pedido persistPedido(Cliente cliente, Local local, EstadoPedido estadoPedido, float total) {
		Pedido pedido = new Pedido(cliente, local, MetodoPago.EFECTIVO);
		pedido.setSubtotal(total - 10f);
		pedido.setCostoEnvio(10f);
		pedido.setTotal(total);
		pedido.setEstadoPedido(estadoPedido);
		pedido.setEstadoPago(EstadoPago.APROBADO);
		return pedidoRepository.save(pedido);
	}
}
