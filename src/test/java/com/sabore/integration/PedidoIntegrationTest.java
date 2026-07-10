/*
 * Tests HTTP del controlador de pedidos del cliente (CU-C4 Realizar pedido): seguridad,
 * contrato del endpoint, historial filtrado/paginado y cálculo de montos.
 * Mercado Pago y las notificaciones se mockean para no contactar servicios externos.
 */
package com.sabore.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.sabore.config.JacksonConfig;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.auth.JwtService;
import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoPago;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.MetodoPago;
import com.sabore.pedido.PagoService;
import com.sabore.pedido.Pedido;
import com.sabore.pedido.PedidoRepository;
import com.sabore.plato.Plato;
import com.sabore.plato.PlatoRepository;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.NotificacionService;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PedidoIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private PlatoRepository platoRepository;

	@Autowired
	private PedidoRepository pedidoRepository;

	@MockitoBean
	private PagoService pagoService;

	@MockitoBean
	private NotificacionService notificacionService;

	@Test
	void crearPedido_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(post("/clientes/yo/pedidos")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"localId\":1,\"items\":[{\"platoId\":1,\"cantidad\":1}],\"metodoPago\":\"EFECTIVO\"}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void crearPedido_efectivo_returnsCreatedYCalculaMontos() throws Exception {
		Cliente cliente = persistCliente(true);
		Local local = persistLocal(Set.of(MetodoPago.EFECTIVO), 10f);
		Plato plato = persistPlato(local, "Milanesa", 100f);
		String token = jwtService.generateToken(cliente.getEmail());

		String body = String.format(
				"{\"localId\":%d,\"items\":[{\"platoId\":%d,\"cantidad\":2}],\"metodoPago\":\"EFECTIVO\",\"propina\":15,\"instrucciones\":\"Sin cebolla\"}",
				local.getId(), plato.getId());

		String responseBody = mockMvc.perform(post("/clientes/yo/pedidos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.estadoPago").value("APROBADO"))
				.andExpect(jsonPath("$.estadoPedido").value("EN_ESPERA"))
				.andExpect(jsonPath("$.initPoint").value(org.hamcrest.Matchers.nullValue()))
				.andReturn()
				.getResponse()
				.getContentAsString();

		Number pedidoId = com.jayway.jsonpath.JsonPath.parse(responseBody).read("$.pedidoId", Number.class);

		// El detalle confirma los montos calculados en backend (subtotal 200, envío 10, propina 15, total 225).
		mockMvc.perform(get("/clientes/yo/pedidos/" + pedidoId)
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.subtotal").value(200.0))
				.andExpect(jsonPath("$.costoEnvio").value(10.0))
				.andExpect(jsonPath("$.propina").value(15.0))
				.andExpect(jsonPath("$.instrucciones").value("Sin cebolla"))
				.andExpect(jsonPath("$.total").value(225.0))
				.andExpect(jsonPath("$.items[0].cantidad").value(2));
	}

	@Test
	void crearPedido_mercadoPago_returnsInitPointYPendiente() throws Exception {
		Cliente cliente = persistCliente(true);
		Local local = persistLocal(Set.of(MetodoPago.MERCADO_PAGO), 10f);
		Plato plato = persistPlato(local, "Pizza", 150f);
		String token = jwtService.generateToken(cliente.getEmail());

		Mockito.when(pagoService.createPreferenciaMercadoPago(Mockito.any(Pedido.class), Mockito.any()))
				.thenReturn("https://mp.test/init-point");

		String body = String.format(
				"{\"localId\":%d,\"items\":[{\"platoId\":%d,\"cantidad\":1}],\"metodoPago\":\"MERCADO_PAGO\"}",
				local.getId(), plato.getId());

		mockMvc.perform(post("/clientes/yo/pedidos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.estadoPago").value("PENDIENTE"))
				.andExpect(jsonPath("$.initPoint").value("https://mp.test/init-point"));
	}

	@Test
	void crearPedido_metodoPagoNoAceptado_returnsUnprocessableEntity() throws Exception {
		Cliente cliente = persistCliente(true);
		Local local = persistLocal(Set.of(MetodoPago.EFECTIVO), 10f);
		Plato plato = persistPlato(local, "Hamburguesa", 90f);
		String token = jwtService.generateToken(cliente.getEmail());

		String body = String.format(
				"{\"localId\":%d,\"items\":[{\"platoId\":%d,\"cantidad\":1}],\"metodoPago\":\"MERCADO_PAGO\"}",
				local.getId(), plato.getId());

		mockMvc.perform(post("/clientes/yo/pedidos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isUnprocessableEntity())
				.andExpect(jsonPath("$.title").value("Método de pago no soportado"));
	}

	@Test
	void getPedido_inexistente_returnsNotFound() throws Exception {
		Cliente cliente = persistCliente(true);
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/clientes/yo/pedidos/99999")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Pedido no encontrado"));
	}

	@Test
	void listPedidos_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(get("/clientes/yo/pedidos")).andExpect(status().isUnauthorized());
	}

	@Test
	void listPedidos_estadoPedido_filtraResultados() throws Exception {
		Cliente cliente = persistCliente(true);
		Local local = persistLocal(Set.of(MetodoPago.EFECTIVO), 10f, "Local Filtro");
		persistPedido(cliente, local, EstadoPedido.EN_ESPERA, LocalDateTime.now());
		persistPedido(cliente, local, EstadoPedido.ENTREGADO, LocalDateTime.now());
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/clientes/yo/pedidos")
						.param("estadoPedido", "EN_ESPERA")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].estadoPedido").value("EN_ESPERA"))
				// La fecha (Instant) debe serializarse en formato dd/MM/yyyy HH:mm:ss (zona Montevideo),
				// no en ISO-8601/UTC: garantiza que el InstantApiSerializer aplica en las respuestas MVC.
				.andExpect(jsonPath("$.content[0].fecha", matchesPattern("\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}:\\d{2}")));
	}

	@Test
	void listPedidos_periodoUltimaSemana_excluyePedidosViejos() throws Exception {
		Cliente cliente = persistCliente(true);
		Local local = persistLocal(Set.of(MetodoPago.EFECTIVO), 10f, "Local Periodo");
		persistPedido(cliente, local, EstadoPedido.ENTREGADO, LocalDateTime.now().minusDays(10));
		persistPedido(cliente, local, EstadoPedido.EN_ESPERA, LocalDateTime.now().minusDays(2));
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/clientes/yo/pedidos")
						.param("periodo", "ULTIMA_SEMANA")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].estadoPedido").value("EN_ESPERA"));
	}

	@Test
	void listPedidos_nombreLocal_filtraPorSubcadena() throws Exception {
		Cliente cliente = persistCliente(true);
		Local pizzeria = persistLocal(Set.of(MetodoPago.EFECTIVO), 10f, "Pizzeria Centro");
		Local burger = persistLocal(Set.of(MetodoPago.EFECTIVO), 10f, "Burger House");
		persistPedido(cliente, pizzeria, EstadoPedido.ENTREGADO, LocalDateTime.now());
		persistPedido(cliente, burger, EstadoPedido.ENTREGADO, LocalDateTime.now());
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/clientes/yo/pedidos")
						.param("nombreLocal", "Pizzeria")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].nombreLocal").value("Pizzeria Centro"));
	}

	@Test
	void listPedidos_paginacion_devuelvePaginasCorrectas() throws Exception {
		Cliente cliente = persistCliente(true);
		Local local = persistLocal(Set.of(MetodoPago.EFECTIVO), 10f, "Local Pagina");
		persistPedido(cliente, local, EstadoPedido.EN_ESPERA, LocalDateTime.now().minusDays(1));
		persistPedido(cliente, local, EstadoPedido.ENTREGADO, LocalDateTime.now());
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/clientes/yo/pedidos")
						.param("page", "0")
						.param("size", "1")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].estadoPedido").value("ENTREGADO"));

		mockMvc.perform(get("/clientes/yo/pedidos")
						.param("page", "1")
						.param("size", "1")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].estadoPedido").value("EN_ESPERA"));
	}

	// ── Helpers de persistencia ───────────────────────────────────────────────

	private Cliente persistCliente(boolean verificado) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		long ci = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 100_000_000L;
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		direccion.setLat(-34.9011);
		direccion.setLon(-56.1645);
		Cliente cliente = new Cliente(
				"cliente-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"Juan",
				"Pérez",
				ci,
				direccion,
				LocalDate.of(1990, 1, 1),
				verificado);
		return clienteRepository.save(cliente);
	}

	private Local persistLocal(Set<MetodoPago> metodos, float precioKM) {
		return persistLocal(metodos, precioKM, "LocalTest");
	}

	private Local persistLocal(Set<MetodoPago> metodos, float precioKM, String nombre) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "Rivera", 200, 2);
		// Mismas coordenadas que el cliente: distancia ≈ 0 → costo de envío = max(0,1) * precioKM.
		direccion.setLat(-34.9011);
		direccion.setLon(-56.1645);
		Local local = new Local(
				"local-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				nombre,
				direccion,
				"Razon Social Test",
				rut,
				"BROU",
				"12345678",
				metodos,
				5,
				precioKM);
		local.setEstaHabilitado(EstadoLocal.HABILITADO);
		local.setEstaDisponible(DisponibilidadLocal.DISPONIBLE);
		return localRepository.save(local);
	}

	private Pedido persistPedido(
			Cliente cliente, Local local, EstadoPedido estadoPedido, LocalDateTime fecha) {
		Pedido pedido = new Pedido(cliente, local, MetodoPago.EFECTIVO);
		pedido.setFecha(fecha.atZone(JacksonConfig.ZONA_APP).toInstant());
		pedido.setSubtotal(100f);
		pedido.setCostoEnvio(10f);
		pedido.setTotal(110f);
		pedido.setEstadoPedido(estadoPedido);
		pedido.setEstadoPago(EstadoPago.APROBADO);
		return pedidoRepository.save(pedido);
	}

	private Plato persistPlato(Local local, String nombre, float precio) {
		Plato plato = new Plato(local, nombre, "Descripción de " + nombre, precio);
		plato.setEstaDisponible(true);
		return platoRepository.save(plato);
	}
}
