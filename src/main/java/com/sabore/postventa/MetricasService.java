/*
 * Servicio de métricas del local autenticado: mapa de calor, ranking de platos (volumen y
 * facturación), densidad por distancia y fricción operativa. Solo datos históricos; filtro
 * opcional por mes (yyyy-MM); sin mes => all-time.
 */
package com.sabore.postventa;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.sabore.config.JacksonConfig;
import com.sabore.enums.DiaSemana;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.Rol;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.MesInvalidoException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.plato.Plato;
import com.sabore.promocion.Promocion;
import com.sabore.usuario.Usuario;
import com.sabore.usuario.UsuarioRepository;
import com.sabore.usuario.local.Local;

@Service
public class MetricasService {

	private static final DateTimeFormatter MES_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");
	private static final int LIMIT_DEFAULT = 5;

	/* Cotas amplias para representar "all-time" sin enlazar parámetros nulos en SQL nativo. */
	private static final Instant INICIO_ALL_TIME = LocalDate.of(1970, 1, 1).atStartOfDay(JacksonConfig.ZONA_APP).toInstant();
	private static final Instant FIN_ALL_TIME = LocalDate.of(2999, 1, 1).atStartOfDay(JacksonConfig.ZONA_APP).toInstant();

	/* Orden canónico de los rangos de distancia. */
	private static final List<String> ORDEN_RANGOS = List.of("0-2", "2-5", "5-10", "10+");

	private final MetricasRepository metricasRepository;
	private final UsuarioRepository usuarioRepository;
	private final ReclamoRepository reclamoRepository;

	public MetricasService(
			MetricasRepository metricasRepository,
			UsuarioRepository usuarioRepository,
			ReclamoRepository reclamoRepository) {
		this.metricasRepository = metricasRepository;
		this.usuarioRepository = usuarioRepository;
		this.reclamoRepository = reclamoRepository;
	}

	@Transactional(readOnly = true)
	public List<MapaPedidosPuntoResponse> getMapaPedidos(String principalEmail, String mes) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);

		RangoFechas rango = parseRangoOpcional(mes);

		return metricasRepository.findMapaPedidos(local.getId(), rango.inicio(), rango.fin()).stream()
				.map(this::toPuntoResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<PlatoVolumenResponse> getPlatosTopVolumen(String principalEmail, String mes, Integer limit) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);

		RangoFechas rango = parseRangoOpcional(mes);
		int tope = limitOrDefault(limit);

		Map<Long, List<Promocion>> promosPorPlato = promosPorPlato(local.getId());

		Map<Long, AcumuladorVolumen> porPlato = new LinkedHashMap<>();
		for (Object[] fila : metricasRepository.findVentasPorPlatoYDia(local.getId(), rango.inicio(), rango.fin())) {
			long platoId = ((Number) fila[0]).longValue();
			String nombre = (String) fila[1];
			LocalDate dia = toLocalDate(fila[2]);
			long cantidad = ((Number) fila[3]).longValue();

			AcumuladorVolumen acc = porPlato.computeIfAbsent(platoId, k -> new AcumuladorVolumen(nombre));
			acc.total += cantidad;
			if (huboPromoVigente(promosPorPlato.get(platoId), dia)) {
				acc.conPromo += cantidad;
			}
		}

		return porPlato.entrySet().stream()
				.map(e -> new PlatoVolumenResponse(
						e.getKey(),
						e.getValue().nombre,
						e.getValue().total,
						porcentaje(e.getValue().conPromo, e.getValue().total)))
				.sorted(Comparator.comparingLong(PlatoVolumenResponse::cantidadVendida).reversed())
				.limit(tope)
				.toList();
	}

	@Transactional(readOnly = true)
	public FacturacionMenuResponse getPlatosTopFacturacion(String principalEmail, String mes, Integer limit) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);

		RangoFechas rango = parseRangoOpcional(mes);
		int tope = limitOrDefault(limit);

		List<Object[]> filas = metricasRepository.findFacturacionPorPlato(local.getId(), rango.inicio(), rango.fin());
		double totalMenu = filas.stream().mapToDouble(f -> ((Number) f[2]).doubleValue()).sum();
		double totalPedidos = metricasRepository.findTotalFacturadoPedidos(local.getId(), rango.inicio(), rango.fin());

		List<PlatoFacturacionResponse> platos = filas.stream()
				.map(f -> {
					long platoId = ((Number) f[0]).longValue();
					String nombre = (String) f[1];
					double facturado = ((Number) f[2]).doubleValue();
					return new PlatoFacturacionResponse(platoId, nombre, redondear(facturado), porcentaje(facturado, totalMenu));
				})
				.sorted(Comparator.comparingDouble(PlatoFacturacionResponse::facturado).reversed())
				.limit(tope)
				.toList();

		return new FacturacionMenuResponse(redondear(totalPedidos), redondear(totalMenu), platos);
	}

	@Transactional(readOnly = true)
	public List<DensidadDistanciaResponse> getDensidadDistancia(String principalEmail, String mes) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);

		RangoFechas rango = parseRangoOpcional(mes);

		Map<String, Long> porRango = new LinkedHashMap<>();
		long total = 0;
		for (Object[] fila : metricasRepository.findDensidadDistancia(local.getId(), rango.inicio(), rango.fin())) {
			String r = (String) fila[0];
			long cantidad = ((Number) fila[1]).longValue();
			porRango.put(r, cantidad);
			total += cantidad;
		}

		List<DensidadDistanciaResponse> resultado = new ArrayList<>();
		for (String r : ORDEN_RANGOS) {
			Long cantidad = porRango.get(r);
			if (cantidad != null) {
				resultado.add(new DensidadDistanciaResponse(r, cantidad, porcentaje(cantidad, total)));
			}
		}
		return resultado;
	}

	@Transactional(readOnly = true)
	public FriccionResponse getFriccion(String principalEmail, String mes) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);

		RangoFechas rango = parseRangoOpcional(mes);

		long totalPedidos = metricasRepository.contarPedidosNoCancelados(local.getId(), rango.inicio(), rango.fin());
		long rechazados = metricasRepository.contarPedidosPorEstado(
				local.getId(), EstadoPedido.RECHAZADO.name(), rango.inicio(), rango.fin());
		long reclamos = metricasRepository.contarReclamos(local.getId(), rango.inicio(), rango.fin());

		return new FriccionResponse(
				totalPedidos,
				rechazados,
				porcentaje(rechazados, totalPedidos),
				reclamos,
				porcentaje(reclamos, totalPedidos));
	}

	// Drill-down del indicador de reclamos de la métrica de fricción: listado paginado
	// (motivo, respuesta del local, estado, cliente) acotado al mismo período que la métrica.
	@Transactional(readOnly = true)
	public Page<ReclamoSimpleResponse> getReclamosFriccion(String principalEmail, String mes, Pageable pageable) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);

		RangoFechas rango = parseRangoOpcional(mes);

		return reclamoRepository
				.findByLocalIdAndPeriodo(local.getId(), rango.inicio(), rango.fin(), pageable)
				.map(reclamo -> new ReclamoSimpleResponse(
						reclamo.getId(),
						reclamo.getPedido().getId(),
						reclamo.getMotivo(),
						reclamo.getEstadoReclamo(),
						reclamo.getCliente().getNombre(),
						reclamo.getRespuestaLocal(),
						reclamo.getPedido().getFecha()));
	}

	// ── Auxiliares ──────────────────────────────────────────────────────────

	private Map<Long, List<Promocion>> promosPorPlato(Long localId) {
		Map<Long, List<Promocion>> map = new LinkedHashMap<>();
		for (Plato plato : metricasRepository.findPlatosConPromociones(localId)) {
			Set<Promocion> promos = plato.getPromociones();
			if (promos != null && !promos.isEmpty()) {
				map.put(plato.getId(), new ArrayList<>(promos));
			}
		}
		return map;
	}

	private boolean huboPromoVigente(List<Promocion> promos, LocalDate dia) {
		if (promos == null || dia == null) {
			return false;
		}
		DiaSemana diaSemana = toDiaSemana(dia);
		for (Promocion promo : promos) {
			boolean dentroDeRango = !dia.isBefore(promo.getFechaInicio()) && !dia.isAfter(promo.getFechaFin());
			boolean aplicaDia = promo.getDiaAplica() == null || promo.getDiaAplica() == diaSemana;
			if (dentroDeRango && aplicaDia) {
				return true;
			}
		}
		return false;
	}

	private DiaSemana toDiaSemana(LocalDate dia) {
		return DiaSemana.values()[dia.getDayOfWeek().getValue() - 1];
	}

	private RangoFechas parseRangoOpcional(String mes) {
		if (!StringUtils.hasText(mes)) {
			return new RangoFechas(INICIO_ALL_TIME, FIN_ALL_TIME);
		}
		YearMonth yearMonth = parseMes(mes);
		return new RangoFechas(
				yearMonth.atDay(1).atStartOfDay(JacksonConfig.ZONA_APP).toInstant(),
				yearMonth.plusMonths(1).atDay(1).atStartOfDay(JacksonConfig.ZONA_APP).toInstant());
	}

	private YearMonth parseMes(String mes) {
		try {
			return YearMonth.parse(mes.trim(), MES_FORMAT);
		} catch (DateTimeParseException ex) {
			throw new MesInvalidoException("Formato de mes inválido; use yyyy-MM (ej. 2026-06)");
		}
	}

	private int limitOrDefault(Integer limit) {
		return (limit == null || limit <= 0) ? LIMIT_DEFAULT : limit;
	}

	private double porcentaje(long parte, long total) {
		return total == 0 ? 0.0 : redondear(parte * 100.0 / total);
	}

	private double porcentaje(double parte, double total) {
		return total == 0 ? 0.0 : redondear(parte * 100.0 / total);
	}

	private double redondear(double valor) {
		return Math.round(valor * 100.0) / 100.0;
	}

	private LocalDate toLocalDate(Object valor) {
		if (valor instanceof java.sql.Date sqlDate) {
			return sqlDate.toLocalDate();
		}
		if (valor instanceof LocalDate localDate) {
			return localDate;
		}
		if (valor instanceof java.sql.Timestamp ts) {
			return ts.toLocalDateTime().toLocalDate();
		}
		return LocalDate.parse(valor.toString());
	}

	private MapaPedidosPuntoResponse toPuntoResponse(Object[] row) {
		double latitud = ((Number) row[0]).doubleValue();
		double longitud = ((Number) row[1]).doubleValue();
		long cantidad = ((Number) row[2]).longValue();
		return new MapaPedidosPuntoResponse(latitud, longitud, cantidad);
	}

	private Local getLocalByEmailOrDeny(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		Usuario usuario = usuarioRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Local no encontrado: " + email));
		if (usuario.getRol() != Rol.LOCAL || !(usuario instanceof Local local)) {
			throw new AccessDeniedException("Solo un local puede acceder a este recurso");
		}
		return local;
	}

	private void assertLocalOperativo(Local local) {
		if (local.getEstaHabilitado() == EstadoLocal.BLOQUEADO) {
			throw new LocalNoHabilitadoException(
					"El local no está habilitado para realizar esta operación");
		}
	}

	private record RangoFechas(Instant inicio, Instant fin) {}

	private static final class AcumuladorVolumen {
		private final String nombre;
		private long total;
		private long conPromo;

		private AcumuladorVolumen(String nombre) {
			this.nombre = nombre;
		}
	}
}
