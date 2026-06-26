/*
 * Tests HTTP de reclamos del cliente: seguridad, alta, listado paginado y detalle.
 */
package com.sabore.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.http.MediaType;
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
class ReclamoIntegrationTest {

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
	void createReclamo_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(post("/clientes/yo/reclamos")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"idPedido\":1,\"motivo\":\"Faltó un producto\"}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void listReclamos_conTokenLocal_returnsForbidden() throws Exception {
		Local local = persistLocal();
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/clientes/yo/reclamos").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void createReclamo_pedidoEntregado_returnsOk() throws Exception {
		Cliente cliente = persistCliente();
		Local local = persistLocal();
		Pedido pedido = persistPedido(cliente, local, EstadoPedido.ENTREGADO);
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(post("/clientes/yo/reclamos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format(
								"{\"idPedido\":%d,\"motivo\":\"El pedido llegó incompleto\"}", pedido.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.idPedido").value(pedido.getId()))
				.andExpect(jsonPath("$.motivo").value("El pedido llegó incompleto"))
				.andExpect(jsonPath("$.estadoReclamo").value("EN_ESPERA"));
	}

	@Test
	void createReclamo_duplicado_returnsConflict() throws Exception {
		Cliente cliente = persistCliente();
		Local local = persistLocal();
		Pedido pedido = persistPedido(cliente, local, EstadoPedido.ENTREGADO);
		String token = jwtService.generateToken(cliente.getEmail());
		String body = String.format("{\"idPedido\":%d,\"motivo\":\"Primer reclamo\"}", pedido.getId());

		mockMvc.perform(post("/clientes/yo/reclamos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isOk());

		mockMvc.perform(post("/clientes/yo/reclamos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("No puede existir otro reclamo para este pedido y cliente"));
	}

	@Test
	void createReclamo_pedidoCancelado_returnsBadRequest() throws Exception {
		Cliente cliente = persistCliente();
		Local local = persistLocal();
		Pedido pedido = persistPedido(cliente, local, EstadoPedido.CANCELADO);
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(post("/clientes/yo/reclamos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format("{\"idPedido\":%d,\"motivo\":\"Tardó mucho\"}", pedido.getId())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("No se puede añadir a un reclamo a un pedido no completado"));
	}

	@Test
	void createReclamo_pedidoEnEspera_returnsOk() throws Exception {
		Cliente cliente = persistCliente();
		Local local = persistLocal();
		Pedido pedido = persistPedido(cliente, local, EstadoPedido.EN_ESPERA);
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(post("/clientes/yo/reclamos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format("{\"idPedido\":%d,\"motivo\":\"Tardó mucho\"}", pedido.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estadoReclamo").value("EN_ESPERA"));
	}

	@Test
	void listReclamos_devuelveReclamosDelCliente() throws Exception {
		Cliente cliente = persistCliente();
		Local local = persistLocal();
		Pedido pedido = persistPedido(cliente, local, EstadoPedido.ENTREGADO);
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(post("/clientes/yo/reclamos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format("{\"idPedido\":%d,\"motivo\":\"Producto frío\"}", pedido.getId())))
				.andExpect(status().isOk());

		mockMvc.perform(get("/clientes/yo/reclamos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].motivo").value("Producto frío"))
				.andExpect(jsonPath("$.content[0].estadoReclamo").value("EN_ESPERA"));
	}

	@Test
	void listReclamos_filtroEstado() throws Exception {
		Cliente cliente = persistCliente();
		Local local = persistLocal();
		Pedido pedido = persistPedido(cliente, local, EstadoPedido.ENTREGADO);
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(post("/clientes/yo/reclamos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format("{\"idPedido\":%d,\"motivo\":\"Demora\"}", pedido.getId())))
				.andExpect(status().isOk());

		mockMvc.perform(get("/clientes/yo/reclamos")
						.param("estado", "EN_ESPERA")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1));

		mockMvc.perform(get("/clientes/yo/reclamos")
						.param("estado", "PROCESADO")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void getReclamo_devuelveDetalle() throws Exception {
		Cliente cliente = persistCliente();
		Local local = persistLocal();
		Pedido pedido = persistPedido(cliente, local, EstadoPedido.ENTREGADO);
		String token = jwtService.generateToken(cliente.getEmail());

		String responseBody = mockMvc.perform(post("/clientes/yo/reclamos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(String.format("{\"idPedido\":%d,\"motivo\":\"Mal empaquetado\"}", pedido.getId())))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();

		Number reclamoId = com.jayway.jsonpath.JsonPath.parse(responseBody).read("$.id", Number.class);

		mockMvc.perform(get("/clientes/yo/reclamos/" + reclamoId)
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.motivo").value("Mal empaquetado"))
				.andExpect(jsonPath("$.idPedido").value(pedido.getId()))
				.andExpect(jsonPath("$.estadoReclamo").value("EN_ESPERA"));
	}

	private Cliente persistCliente() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		long ci = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 100_000_000L;
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		Cliente cliente = new Cliente(
				"cliente-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"Juan",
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

	private Pedido persistPedido(Cliente cliente, Local local, EstadoPedido estadoPedido) {
		Pedido pedido = new Pedido(cliente, local, MetodoPago.EFECTIVO);
		pedido.setFecha(LocalDateTime.now());
		pedido.setSubtotal(100f);
		pedido.setCostoEnvio(10f);
		pedido.setTotal(110f);
		pedido.setEstadoPedido(estadoPedido);
		pedido.setEstadoPago(EstadoPago.APROBADO);
		return pedidoRepository.save(pedido);
	}
}
