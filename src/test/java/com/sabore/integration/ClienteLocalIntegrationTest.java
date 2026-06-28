/*
 * Tests HTTP del listado de clientes del local: seguridad, filtros (departamento, rango), orden y paginación.
 */
package com.sabore.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.auth.JwtService;
import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoPago;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.MetodoPago;
import com.sabore.pedido.Pedido;
import com.sabore.pedido.PedidoRepository;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClienteLocalIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private PedidoRepository pedidoRepository;

	@Test
	void listarClientes_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(get("/locales/yo/clientes"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void listarClientes_conTokenCliente_returnsForbidden() throws Exception {
		Cliente cliente = persistCliente("Juan", Departamento.MONTEVIDEO);
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/locales/yo/clientes")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void listarClientes_filtraRangoYOrdenaPorCantidadDesc() throws Exception {
		Local local = persistLocal();
		Cliente pocos = persistCliente("Ana", Departamento.MONTEVIDEO);
		Cliente medios = persistCliente("Beto", Departamento.MONTEVIDEO);
		Cliente muchos = persistCliente("Caro", Departamento.MONTEVIDEO);
		persistPedidos(pocos, local, EstadoPedido.ENTREGADO, 3);
		persistPedidos(medios, local, EstadoPedido.ENTREGADO, 7);
		persistPedidos(muchos, local, EstadoPedido.ENTREGADO, 9);
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/clientes")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("rango", "MAS_DE_5")
						.param("orden", "CANTIDAD_DESC"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.size").value(20))
				.andExpect(jsonPath("$.content.length()").value(2))
				.andExpect(jsonPath("$.content[0].clienteId").value(muchos.getId()))
				.andExpect(jsonPath("$.content[0].cantidadPedidosEntregados").value(9))
				.andExpect(jsonPath("$.content[1].clienteId").value(medios.getId()));
	}

	@Test
	void listarClientes_filtraPorDepartamento() throws Exception {
		Local local = persistLocal();
		Cliente mvd = persistCliente("Montevideana", Departamento.MONTEVIDEO);
		Cliente canelones = persistCliente("Canaria", Departamento.CANELONES);
		persistPedidos(mvd, local, EstadoPedido.ENTREGADO, 1);
		persistPedidos(canelones, local, EstadoPedido.ENTREGADO, 1);
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/clientes")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("departamento", "CANELONES"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].clienteId").value(canelones.getId()))
				.andExpect(jsonPath("$.content[0].departamento").value("CANELONES"));
	}

	@Test
	void listarClientes_excluyeClientesSinEntregado() throws Exception {
		Local local = persistLocal();
		Cliente conEntregado = persistCliente("Conentregado", Departamento.MONTEVIDEO);
		Cliente soloEspera = persistCliente("Soloespera", Departamento.MONTEVIDEO);
		persistPedidos(conEntregado, local, EstadoPedido.ENTREGADO, 1);
		persistPedidos(soloEspera, local, EstadoPedido.EN_ESPERA, 1);
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/clientes")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].clienteId").value(conEntregado.getId()));
	}

	private Cliente persistCliente(String nombre, Departamento departamento) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		long ci = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 100_000_000L;
		Direccion direccion = new Direccion(departamento, "Centro", "18 de Julio", 100, 1);
		Cliente cliente = new Cliente(
				"cliente-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				nombre,
				"Pérez",
				ci,
				direccion,
				LocalDate.of(1990, 1, 1),
				true);
		return clienteRepository.save(cliente);
	}

	private Local persistLocal() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "Rivera", 200, 2);
		Local local = new Local(
				"local-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"LocalTest",
				direccion,
				"Razon Social Test",
				rut,
				"BROU",
				"12345678",
				Set.of(MetodoPago.EFECTIVO),
				5,
				10f);
		local.setEstaHabilitado(EstadoLocal.HABILITADO);
		local.setEstaDisponible(DisponibilidadLocal.DISPONIBLE);
		return localRepository.save(local);
	}

	private void persistPedidos(Cliente cliente, Local local, EstadoPedido estado, int cantidad) {
		for (int i = 0; i < cantidad; i++) {
			Pedido pedido = new Pedido(cliente, local, MetodoPago.EFECTIVO);
			pedido.setFecha(LocalDateTime.now());
			pedido.setSubtotal(100f);
			pedido.setCostoEnvio(10f);
			pedido.setTotal(110f);
			pedido.setEstadoPedido(estado);
			pedido.setEstadoPago(EstadoPago.APROBADO);
			pedidoRepository.save(pedido);
		}
	}
}
