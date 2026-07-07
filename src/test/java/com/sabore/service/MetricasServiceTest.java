/*
 * Tests unitarios de MetricasService: parseo de mes, autorización del local, mapeo de agregados
 * y cálculo de rankings (volumen con % de promoción, facturación), densidad y fricción.
 */
package com.sabore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Date;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoReclamo;
import com.sabore.enums.MetodoPago;
import com.sabore.enums.Rol;
import com.sabore.exception.MesInvalidoException;
import com.sabore.pedido.Pedido;
import com.sabore.plato.Plato;
import com.sabore.postventa.DensidadDistanciaResponse;
import com.sabore.postventa.FacturacionMenuResponse;
import com.sabore.postventa.FriccionResponse;
import com.sabore.postventa.MapaPedidosPuntoResponse;
import com.sabore.postventa.MetricasRepository;
import com.sabore.postventa.MetricasService;
import com.sabore.postventa.PlatoVolumenResponse;
import com.sabore.postventa.Reclamo;
import com.sabore.postventa.ReclamoRepository;
import com.sabore.postventa.ReclamoSimpleResponse;
import com.sabore.promocion.Promocion;
import com.sabore.support.PlatoBuilder;
import com.sabore.support.PromocionBuilder;
import com.sabore.usuario.Direccion;
import com.sabore.config.JacksonConfig;
import com.sabore.usuario.UsuarioRepository;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.local.Local;

@ExtendWith(MockitoExtension.class)
class MetricasServiceTest {

	private static final String EMAIL_LOCAL = "local@test.com";
	private static final long LOCAL_ID = 10L;
	private static final Instant INICIO_ALL_TIME = LocalDate.of(1970, 1, 1).atStartOfDay(JacksonConfig.ZONA_APP).toInstant();
	private static final Instant FIN_ALL_TIME = LocalDate.of(2999, 1, 1).atStartOfDay(JacksonConfig.ZONA_APP).toInstant();

	@Mock
	private MetricasRepository metricasRepository;

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private ReclamoRepository reclamoRepository;

	@InjectMocks
	private MetricasService metricasService;

	private Local local;

	@BeforeEach
	void setUp() {
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "Rivera", 200, 2);
		local = new Local(
				EMAIL_LOCAL,
				"$2a$10$dummy",
				"LocalTest",
				direccion,
				"Razon Social",
				"123456789012",
				"BROU",
				"12345678",
				Set.of(MetodoPago.EFECTIVO),
				5,
				10f);
		local.setEstaHabilitado(EstadoLocal.HABILITADO);
		local.setEstaDisponible(DisponibilidadLocal.DISPONIBLE);
		ReflectionTestUtils.setField(local, "id", LOCAL_ID);
	}

	@Test
	void getMapaPedidos_mesValido_invocaRepoConRangoYMapeaRespuesta() {
		when(usuarioRepository.findByEmail(EMAIL_LOCAL)).thenReturn(Optional.of(local));
		Instant inicio = LocalDate.of(2026, 6, 1).atStartOfDay(JacksonConfig.ZONA_APP).toInstant();
		Instant fin = LocalDate.of(2026, 7, 1).atStartOfDay(JacksonConfig.ZONA_APP).toInstant();
		List<Object[]> filas = new ArrayList<>();
		filas.add(new Object[] {-34.891, -56.162, 45L});
		when(metricasRepository.findMapaPedidos(LOCAL_ID, inicio, fin)).thenReturn(filas);

		List<MapaPedidosPuntoResponse> result = metricasService.getMapaPedidos(EMAIL_LOCAL, "2026-06");

		assertThat(result).hasSize(1);
		assertThat(result.get(0).latitud()).isEqualTo(-34.891);
		assertThat(result.get(0).longitud()).isEqualTo(-56.162);
		assertThat(result.get(0).cantidad()).isEqualTo(45L);
		verify(metricasRepository).findMapaPedidos(eq(LOCAL_ID), eq(inicio), eq(fin));
	}

	@Test
	void getMapaPedidos_sinMes_usaRangoAllTime() {
		when(usuarioRepository.findByEmail(EMAIL_LOCAL)).thenReturn(Optional.of(local));
		when(metricasRepository.findMapaPedidos(LOCAL_ID, INICIO_ALL_TIME, FIN_ALL_TIME))
				.thenReturn(new ArrayList<>());

		metricasService.getMapaPedidos(EMAIL_LOCAL, null);

		verify(metricasRepository).findMapaPedidos(eq(LOCAL_ID), eq(INICIO_ALL_TIME), eq(FIN_ALL_TIME));
	}

	@Test
	void getMapaPedidos_mesInvalido_lanzaMesInvalidoException() {
		when(usuarioRepository.findByEmail(EMAIL_LOCAL)).thenReturn(Optional.of(local));

		assertThatThrownBy(() -> metricasService.getMapaPedidos(EMAIL_LOCAL, "jun-2026"))
				.isInstanceOf(MesInvalidoException.class)
				.hasMessageContaining("yyyy-MM");
	}

	@Test
	void getMapaPedidos_emailCliente_lanzaAccessDenied() {
		Cliente cliente = mock(Cliente.class);
		when(cliente.getRol()).thenReturn(Rol.CLIENTE);
		when(usuarioRepository.findByEmail("cliente@test.com")).thenReturn(Optional.of(cliente));

		assertThatThrownBy(() -> metricasService.getMapaPedidos("cliente@test.com", "2026-06"))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void getPlatosTopVolumen_ordenaPorCantidadYCalculaPorcentajePromo() {
		when(usuarioRepository.findByEmail(EMAIL_LOCAL)).thenReturn(Optional.of(local));

		Plato pizza = PlatoBuilder.unPlato(local).nombre("Pizza").withId(100L).build();
		Promocion promoJunio = PromocionBuilder.unaPromocion(local)
				.fechaInicio(LocalDate.of(2026, 6, 1))
				.fechaFin(LocalDate.of(2026, 6, 30))
				.diaAplica(null)
				.build();
		pizza.setPromociones(Set.of(promoJunio));
		Plato empanada = PlatoBuilder.unPlato(local).nombre("Empanada").withId(200L).build();
		empanada.setPromociones(Set.of());
		when(metricasRepository.findPlatosConPromociones(LOCAL_ID)).thenReturn(List.of(pizza, empanada));

		List<Object[]> ventas = new ArrayList<>();
		ventas.add(new Object[] {100L, "Pizza", Date.valueOf(LocalDate.of(2026, 6, 10)), 30L});
		ventas.add(new Object[] {100L, "Pizza", Date.valueOf(LocalDate.of(2026, 5, 10)), 10L});
		ventas.add(new Object[] {200L, "Empanada", Date.valueOf(LocalDate.of(2026, 6, 5)), 50L});
		when(metricasRepository.findVentasPorPlatoYDia(LOCAL_ID, INICIO_ALL_TIME, FIN_ALL_TIME))
				.thenReturn(ventas);

		List<PlatoVolumenResponse> result = metricasService.getPlatosTopVolumen(EMAIL_LOCAL, null, null);

		assertThat(result).hasSize(2);
		assertThat(result.get(0).nombre()).isEqualTo("Empanada");
		assertThat(result.get(0).cantidadVendida()).isEqualTo(50L);
		assertThat(result.get(0).porcentajeConPromocion()).isEqualTo(0.0);
		assertThat(result.get(1).nombre()).isEqualTo("Pizza");
		assertThat(result.get(1).cantidadVendida()).isEqualTo(40L);
		assertThat(result.get(1).porcentajeConPromocion()).isEqualTo(75.0);
	}

	@Test
	void getPlatosTopVolumen_respetaLimit() {
		when(usuarioRepository.findByEmail(EMAIL_LOCAL)).thenReturn(Optional.of(local));
		when(metricasRepository.findPlatosConPromociones(LOCAL_ID)).thenReturn(List.of());

		List<Object[]> ventas = new ArrayList<>();
		ventas.add(new Object[] {1L, "A", Date.valueOf(LocalDate.of(2026, 6, 1)), 10L});
		ventas.add(new Object[] {2L, "B", Date.valueOf(LocalDate.of(2026, 6, 1)), 20L});
		ventas.add(new Object[] {3L, "C", Date.valueOf(LocalDate.of(2026, 6, 1)), 30L});
		when(metricasRepository.findVentasPorPlatoYDia(LOCAL_ID, INICIO_ALL_TIME, FIN_ALL_TIME))
				.thenReturn(ventas);

		List<PlatoVolumenResponse> result = metricasService.getPlatosTopVolumen(EMAIL_LOCAL, null, 2);

		assertThat(result).hasSize(2);
		assertThat(result.get(0).nombre()).isEqualTo("C");
		assertThat(result.get(1).nombre()).isEqualTo("B");
	}

	@Test
	void getPlatosTopFacturacion_calculaTotalesYPorcentajes() {
		when(usuarioRepository.findByEmail(EMAIL_LOCAL)).thenReturn(Optional.of(local));

		List<Object[]> filas = new ArrayList<>();
		filas.add(new Object[] {100L, "Pizza", 1000.0});
		filas.add(new Object[] {200L, "Empanada", 3000.0});
		when(metricasRepository.findFacturacionPorPlato(LOCAL_ID, INICIO_ALL_TIME, FIN_ALL_TIME))
				.thenReturn(filas);
		when(metricasRepository.findTotalFacturadoPedidos(LOCAL_ID, INICIO_ALL_TIME, FIN_ALL_TIME))
				.thenReturn(5000.0);

		FacturacionMenuResponse result = metricasService.getPlatosTopFacturacion(EMAIL_LOCAL, null, null);

		assertThat(result.totalFacturadoMenu()).isEqualTo(4000.0);
		assertThat(result.totalFacturadoPedidos()).isEqualTo(5000.0);
		assertThat(result.platos()).hasSize(2);
		assertThat(result.platos().get(0).nombre()).isEqualTo("Empanada");
		assertThat(result.platos().get(0).facturado()).isEqualTo(3000.0);
		assertThat(result.platos().get(0).porcentaje()).isEqualTo(75.0);
		assertThat(result.platos().get(1).nombre()).isEqualTo("Pizza");
		assertThat(result.platos().get(1).porcentaje()).isEqualTo(25.0);
	}

	@Test
	void getDensidadDistancia_ordenaRangosYCalculaPorcentajes() {
		when(usuarioRepository.findByEmail(EMAIL_LOCAL)).thenReturn(Optional.of(local));

		List<Object[]> filas = new ArrayList<>();
		filas.add(new Object[] {"2-5", 3L});
		filas.add(new Object[] {"0-2", 1L});
		when(metricasRepository.findDensidadDistancia(LOCAL_ID, INICIO_ALL_TIME, FIN_ALL_TIME))
				.thenReturn(filas);

		List<DensidadDistanciaResponse> result = metricasService.getDensidadDistancia(EMAIL_LOCAL, null);

		assertThat(result).hasSize(2);
		assertThat(result.get(0).rango()).isEqualTo("0-2");
		assertThat(result.get(0).cantidad()).isEqualTo(1L);
		assertThat(result.get(0).porcentaje()).isEqualTo(25.0);
		assertThat(result.get(1).rango()).isEqualTo("2-5");
		assertThat(result.get(1).porcentaje()).isEqualTo(75.0);
	}

	@Test
	void getFriccion_calculaPorcentajesSobreNoCancelados() {
		when(usuarioRepository.findByEmail(EMAIL_LOCAL)).thenReturn(Optional.of(local));
		when(metricasRepository.contarPedidosNoCancelados(LOCAL_ID, INICIO_ALL_TIME, FIN_ALL_TIME))
				.thenReturn(100L);
		when(metricasRepository.contarPedidosPorEstado(LOCAL_ID, "RECHAZADO", INICIO_ALL_TIME, FIN_ALL_TIME))
				.thenReturn(10L);
		when(metricasRepository.contarReclamos(LOCAL_ID, INICIO_ALL_TIME, FIN_ALL_TIME)).thenReturn(5L);

		FriccionResponse result = metricasService.getFriccion(EMAIL_LOCAL, null);

		assertThat(result.totalPedidos()).isEqualTo(100L);
		assertThat(result.rechazados()).isEqualTo(10L);
		assertThat(result.porcentajeRechazados()).isEqualTo(10.0);
		assertThat(result.reclamos()).isEqualTo(5L);
		assertThat(result.porcentajeReclamos()).isEqualTo(5.0);
	}

	@Test
	void getReclamosFriccion_mapeaReclamoYUsaPeriodoYPaginacion() {
		when(usuarioRepository.findByEmail(EMAIL_LOCAL)).thenReturn(Optional.of(local));

		Instant fechaPedido = LocalDate.of(2026, 6, 20).atTime(15, 30).atZone(JacksonConfig.ZONA_APP).toInstant();
		Cliente cliente = mock(Cliente.class);
		when(cliente.getNombre()).thenReturn("Juan");
		Pedido pedido = mock(Pedido.class);
		when(pedido.getId()).thenReturn(5L);
		when(pedido.getFecha()).thenReturn(fechaPedido);
		Reclamo reclamo = mock(Reclamo.class);
		when(reclamo.getId()).thenReturn(1L);
		when(reclamo.getPedido()).thenReturn(pedido);
		when(reclamo.getCliente()).thenReturn(cliente);
		when(reclamo.getMotivo()).thenReturn("Llegó frío");
		when(reclamo.getEstadoReclamo()).thenReturn(EstadoReclamo.EN_ESPERA);
		when(reclamo.getRespuestaLocal()).thenReturn("");

		Pageable pageable = PageRequest.of(0, 10);
		Page<Reclamo> pagina = new PageImpl<>(List.of(reclamo), pageable, 1);
		when(reclamoRepository.findByLocalIdAndPeriodo(
						eq(LOCAL_ID), eq(INICIO_ALL_TIME), eq(FIN_ALL_TIME), any(Pageable.class)))
				.thenReturn(pagina);

		Page<ReclamoSimpleResponse> result = metricasService.getReclamosFriccion(EMAIL_LOCAL, null, pageable);

		assertThat(result.getTotalElements()).isEqualTo(1);
		ReclamoSimpleResponse dto = result.getContent().get(0);
		assertThat(dto.getId()).isEqualTo(1L);
		assertThat(dto.getIdPedido()).isEqualTo(5L);
		assertThat(dto.getMotivo()).isEqualTo("Llegó frío");
		assertThat(dto.getNombreCliente()).isEqualTo("Juan");
		assertThat(dto.getRespuestaLocal()).isEmpty();
		assertThat(dto.getFechaPedido()).isEqualTo(fechaPedido);
		verify(reclamoRepository)
				.findByLocalIdAndPeriodo(eq(LOCAL_ID), eq(INICIO_ALL_TIME), eq(FIN_ALL_TIME), any(Pageable.class));
	}
}
