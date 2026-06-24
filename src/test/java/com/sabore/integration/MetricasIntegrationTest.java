/*
 * Tests HTTP del mapa de calor de pedidos del local: seguridad, agrupación geográfica y filtros.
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
class MetricasIntegrationTest {

	private static final String MES = "2026-06";
	private static final LocalDateTime FECHA_EN_MES = LocalDateTime.of(2026, 6, 15, 12, 0);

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
	void getMapaPedidos_sinToken_returnsUnauthorized() throws Exception {
		mockMvc.perform(get("/locales/yo/metricas/mapa-pedidos").param("mes", MES))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void getMapaPedidos_conTokenCliente_returnsForbidden() throws Exception {
		Cliente cliente = persistClienteConGeo(-34.891, -56.162);
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/mapa-pedidos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("mes", MES))
				.andExpect(status().isForbidden());
	}

	@Test
	void getMapaPedidos_dosPedidosEntregadosMismaGeo_agrupaCantidad() throws Exception {
		Cliente cliente = persistClienteConGeo(-34.89123, -56.16245);
		Local local = persistLocal();
		persistPedido(cliente, local, EstadoPedido.ENTREGADO, FECHA_EN_MES);
		persistPedido(cliente, local, EstadoPedido.ENTREGADO, FECHA_EN_MES.plusHours(1));
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/mapa-pedidos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("mes", MES))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].latitud").value(-34.891))
				.andExpect(jsonPath("$[0].longitud").value(-56.162))
				.andExpect(jsonPath("$[0].cantidad").value(2));
	}

	@Test
	void getMapaPedidos_pedidoEnEspera_noCuenta() throws Exception {
		Cliente cliente = persistClienteConGeo(-34.891, -56.162);
		Local local = persistLocal();
		persistPedido(cliente, local, EstadoPedido.EN_ESPERA, FECHA_EN_MES);
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/mapa-pedidos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("mes", MES))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void getMapaPedidos_pedidoMesAnterior_noCuenta() throws Exception {
		Cliente cliente = persistClienteConGeo(-34.891, -56.162);
		Local local = persistLocal();
		persistPedido(cliente, local, EstadoPedido.ENTREGADO, LocalDateTime.of(2026, 5, 31, 23, 59));
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/mapa-pedidos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("mes", MES))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void getMapaPedidos_clienteSinCoordenadas_noCuenta() throws Exception {
		Cliente cliente = persistClienteSinGeo();
		Local local = persistLocal();
		persistPedido(cliente, local, EstadoPedido.ENTREGADO, FECHA_EN_MES);
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/mapa-pedidos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("mes", MES))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void getMapaPedidos_sinPedidosEnMes_devuelveListaVacia() throws Exception {
		Local local = persistLocal();
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/mapa-pedidos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("mes", MES))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void getMapaPedidos_mesInvalido_returnsBadRequest() throws Exception {
		Local local = persistLocal();
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/mapa-pedidos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("mes", "jun-2026"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Mes inválido"));
	}

	private Cliente persistClienteConGeo(double lat, double lon) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		long ci = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 100_000_000L;
		Direccion direccion =
				new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1, lat, lon);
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

	private Cliente persistClienteSinGeo() {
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

	private Pedido persistPedido(
			Cliente cliente, Local local, EstadoPedido estadoPedido, LocalDateTime fecha) {
		Pedido pedido = new Pedido(cliente, local, MetodoPago.EFECTIVO);
		pedido.setFecha(fecha);
		pedido.setSubtotal(100f);
		pedido.setCostoEnvio(10f);
		pedido.setTotal(110f);
		pedido.setEstadoPedido(estadoPedido);
		pedido.setEstadoPago(EstadoPago.APROBADO);
		return pedidoRepository.save(pedido);
	}
}
