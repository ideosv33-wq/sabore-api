/*
 * Tests HTTP del mapa de calor de pedidos del local: seguridad, agrupación geográfica y filtros.
 */
package com.sabore.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.sabore.config.JacksonConfig;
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
import com.sabore.pedido.ItemPedido;
import com.sabore.pedido.Pedido;
import com.sabore.pedido.PedidoRepository;
import com.sabore.plato.Plato;
import com.sabore.plato.PlatoRepository;
import com.sabore.postventa.Reclamo;
import com.sabore.postventa.ReclamoRepository;
import com.sabore.promocion.Promocion;
import com.sabore.promocion.PromocionRepository;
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

	@Autowired
	private PlatoRepository platoRepository;

	@Autowired
	private PromocionRepository promocionRepository;

	@Autowired
	private ReclamoRepository reclamoRepository;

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

	@Test
	void getMapaPedidos_sinMes_incluyePedidosDeVariosMeses() throws Exception {
		Cliente cliente = persistClienteConGeo(-34.891, -56.162);
		Local local = persistLocal();
		persistPedido(cliente, local, EstadoPedido.ENTREGADO, FECHA_EN_MES);
		persistPedido(cliente, local, EstadoPedido.ENTREGADO, LocalDateTime.of(2026, 5, 10, 12, 0));
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/mapa-pedidos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].cantidad").value(2));
	}

	@Test
	void getPlatosTopVolumen_conTokenCliente_returnsForbidden() throws Exception {
		Cliente cliente = persistClienteConGeo(-34.891, -56.162);
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/platos-top-volumen")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("mes", MES))
				.andExpect(status().isForbidden());
	}

	@Test
	void getPlatosTopVolumen_ordenaYCalculaPorcentajePromo() throws Exception {
		Cliente cliente = persistClienteConGeo(-34.891, -56.162);
		Local local = persistLocal();
		Plato pizza = persistPlato(local, "Pizza", 100f);
		Plato empanada = persistPlato(local, "Empanada", 50f);
		persistPromocion(pizza, local, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30));
		persistPedidoConItem(cliente, local, EstadoPedido.ENTREGADO, FECHA_EN_MES, pizza, 3, 100f, 350f);
		persistPedidoConItem(cliente, local, EstadoPedido.ENVIADO, FECHA_EN_MES, empanada, 5, 50f, 300f);
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/platos-top-volumen")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("mes", MES))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].nombre").value("Empanada"))
				.andExpect(jsonPath("$[0].cantidadVendida").value(5))
				.andExpect(jsonPath("$[0].porcentajeConPromocion").value(0.0))
				.andExpect(jsonPath("$[1].nombre").value("Pizza"))
				.andExpect(jsonPath("$[1].cantidadVendida").value(3))
				.andExpect(jsonPath("$[1].porcentajeConPromocion").value(100.0));
	}

	@Test
	void getPlatosTopFacturacion_calculaTotalesYRanking() throws Exception {
		Cliente cliente = persistClienteConGeo(-34.891, -56.162);
		Local local = persistLocal();
		Plato pizza = persistPlato(local, "Pizza", 100f);
		Plato empanada = persistPlato(local, "Empanada", 50f);
		persistPedidoConItem(cliente, local, EstadoPedido.ENTREGADO, FECHA_EN_MES, pizza, 3, 100f, 350f);
		persistPedidoConItem(cliente, local, EstadoPedido.ENVIADO, FECHA_EN_MES, empanada, 5, 50f, 300f);
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/platos-top-facturacion")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("mes", MES))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalFacturadoMenu").value(550.0))
				.andExpect(jsonPath("$.totalFacturadoPedidos").value(650.0))
				.andExpect(jsonPath("$.platos.length()").value(2))
				.andExpect(jsonPath("$.platos[0].nombre").value("Pizza"))
				.andExpect(jsonPath("$.platos[0].facturado").value(300.0));
	}

	@Test
	void getDensidadDistancia_agrupaPorRangoDeKm() throws Exception {
		Local local = persistLocalConGeo(-34.900, -56.160);
		Cliente cerca = persistClienteConGeo(-34.900, -56.160);
		Cliente media = persistClienteConGeo(-34.875, -56.160);
		Cliente lejos = persistClienteConGeo(-34.850, -56.160);
		persistPedido(cerca, local, EstadoPedido.ENTREGADO, FECHA_EN_MES);
		persistPedido(media, local, EstadoPedido.ENTREGADO, FECHA_EN_MES);
		persistPedido(lejos, local, EstadoPedido.ENVIADO, FECHA_EN_MES);
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/densidad-distancia")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("mes", MES))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(3))
				.andExpect(jsonPath("$[0].rango").value("0-2"))
				.andExpect(jsonPath("$[0].cantidad").value(1))
				.andExpect(jsonPath("$[1].rango").value("2-5"))
				.andExpect(jsonPath("$[2].rango").value("5-10"));
	}

	@Test
	void getFriccion_calculaRechazadosYReclamos() throws Exception {
		Cliente cliente = persistClienteConGeo(-34.891, -56.162);
		Local local = persistLocal();
		Pedido entregado = persistPedido(cliente, local, EstadoPedido.ENTREGADO, FECHA_EN_MES);
		persistPedido(cliente, local, EstadoPedido.ENTREGADO, FECHA_EN_MES.plusHours(1));
		persistPedido(cliente, local, EstadoPedido.ENVIADO, FECHA_EN_MES);
		persistPedido(cliente, local, EstadoPedido.RECHAZADO, FECHA_EN_MES);
		persistPedido(cliente, local, EstadoPedido.CANCELADO, FECHA_EN_MES);
		persistReclamo(cliente, entregado, "Llegó frío", "");
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/friccion")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("mes", MES))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalPedidos").value(4))
				.andExpect(jsonPath("$.rechazados").value(1))
				.andExpect(jsonPath("$.porcentajeRechazados").value(25.0))
				.andExpect(jsonPath("$.reclamos").value(1))
				.andExpect(jsonPath("$.porcentajeReclamos").value(25.0));
	}

	@Test
	void getReclamosFriccion_conTokenCliente_returnsForbidden() throws Exception {
		Cliente cliente = persistClienteConGeo(-34.891, -56.162);
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/friccion/reclamos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("mes", MES))
				.andExpect(status().isForbidden());
	}

	@Test
	void getReclamosFriccion_listaReclamosDelPeriodoPaginados() throws Exception {
		Cliente cliente = persistClienteConGeo(-34.891, -56.162);
		Local local = persistLocal();
		Pedido enMes = persistPedido(cliente, local, EstadoPedido.ENTREGADO, FECHA_EN_MES);
		Pedido mesAnterior =
				persistPedido(cliente, local, EstadoPedido.ENTREGADO, LocalDateTime.of(2026, 5, 10, 12, 0));
		persistReclamo(cliente, enMes, "Llegó frío", "Reenviamos");
		persistReclamo(cliente, mesAnterior, "Faltó un item", "");
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/friccion/reclamos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.param("mes", MES))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.size").value(10))
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].motivo").value("Llegó frío"))
				.andExpect(jsonPath("$.content[0].respuestaLocal").value("Reenviamos"))
				.andExpect(jsonPath("$.content[0].idPedido").value(enMes.getId()));
	}

	@Test
	void getReclamosFriccion_sinMes_incluyeTodosLosPeriodos() throws Exception {
		Cliente cliente = persistClienteConGeo(-34.891, -56.162);
		Local local = persistLocal();
		Pedido enMes = persistPedido(cliente, local, EstadoPedido.ENTREGADO, FECHA_EN_MES);
		Pedido mesAnterior =
				persistPedido(cliente, local, EstadoPedido.ENTREGADO, LocalDateTime.of(2026, 5, 10, 12, 0));
		persistReclamo(cliente, enMes, "Llegó frío", "Reenviamos");
		persistReclamo(cliente, mesAnterior, "Faltó un item", "");
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/locales/yo/metricas/friccion/reclamos")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2));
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

	private Local persistLocalConGeo(double lat, double lon) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "Rivera", 200, 2, lat, lon);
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

	private Plato persistPlato(Local local, String nombre, float precio) {
		Plato plato = new Plato(local, nombre, "Descripción de " + nombre, precio);
		return platoRepository.save(plato);
	}

	private void persistPromocion(Plato plato, Local local, LocalDate inicio, LocalDate fin) {
		Promocion promocion = new Promocion(local, inicio, fin, null, 15);
		promocion = promocionRepository.save(promocion);
		plato.setPromociones(Set.of(promocion));
		platoRepository.save(plato);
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

	private Pedido persistPedidoConItem(
			Cliente cliente,
			Local local,
			EstadoPedido estadoPedido,
			LocalDateTime fecha,
			Plato plato,
			int cantidad,
			float precioUnitario,
			float total) {
		Pedido pedido = new Pedido(cliente, local, MetodoPago.EFECTIVO);
		pedido.setFecha(fecha.atZone(JacksonConfig.ZONA_APP).toInstant());
		pedido.setSubtotal(precioUnitario * cantidad);
		pedido.setCostoEnvio(10f);
		pedido.setTotal(total);
		pedido.setEstadoPedido(estadoPedido);
		pedido.setEstadoPago(EstadoPago.APROBADO);
		pedido.agregarItem(new ItemPedido(plato, cantidad, precioUnitario));
		return pedidoRepository.save(pedido);
	}

	private Reclamo persistReclamo(Cliente cliente, Pedido pedido, String motivo, String respuestaLocal) {
		Reclamo reclamo = new Reclamo(cliente, pedido, motivo, respuestaLocal);
		return reclamoRepository.save(reclamo);
	}
}
