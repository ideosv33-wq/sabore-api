/*
 * Controlador REST de métricas del local autenticado: mapa de calor, ranking de platos
 * (volumen y facturación), densidad por distancia y fricción operativa.
 */
package com.sabore.postventa;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/locales/yo/metricas")
@Tag(name = "Postventa", description = "Favoritos, reclamos y métricas del cliente y del local")
public class MetricasController {

	private final MetricasService metricasService;

	public MetricasController(MetricasService metricasService) {
		this.metricasService = metricasService;
	}

	@GetMapping("/mapa-pedidos")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Mapa de calor de pedidos entregados",
			description =
					"Agrupa pedidos ENTREGADOS por cuadrante geográfico (lat/lon truncados a 3 decimales, ~110 m). "
							+ "Query mes opcional (yyyy-MM); si se omite, all-time.")
	public List<MapaPedidosPuntoResponse> getMapaPedidos(
			@AuthenticationPrincipal String email, @RequestParam(required = false) String mes) {
		return metricasService.getMapaPedidos(email, mes);
	}

	@GetMapping("/platos-top-volumen")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Top de platos por volumen vendido",
			description =
					"Ranking de platos por unidades vendidas (pedidos ENVIADO/ENTREGADO) con el porcentaje "
							+ "aproximado vendido bajo promoción vigente. Query mes opcional (yyyy-MM); limit por defecto 5.")
	public List<PlatoVolumenResponse> getPlatosTopVolumen(
			@AuthenticationPrincipal String email,
			@RequestParam(required = false) String mes,
			@RequestParam(required = false) Integer limit) {
		return metricasService.getPlatosTopVolumen(email, mes, limit);
	}

	@GetMapping("/platos-top-facturacion")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Top de platos por facturación",
			description =
					"Ranking de platos por monto facturado (precio unitario x cantidad, pedidos ENVIADO/ENTREGADO) "
							+ "con su participación porcentual y los totales del período. Query mes opcional (yyyy-MM); limit por defecto 5.")
	public FacturacionMenuResponse getPlatosTopFacturacion(
			@AuthenticationPrincipal String email,
			@RequestParam(required = false) String mes,
			@RequestParam(required = false) Integer limit) {
		return metricasService.getPlatosTopFacturacion(email, mes, limit);
	}

	@GetMapping("/densidad-distancia")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Densidad de pedidos por rango de distancia",
			description =
					"Agrupa pedidos ENVIADO/ENTREGADO por rango de distancia (km) entre cliente y local "
							+ "(haversine): 0-2, 2-5, 5-10 y 10+. Query mes opcional (yyyy-MM); si se omite, all-time.")
	public List<DensidadDistanciaResponse> getDensidadDistancia(
			@AuthenticationPrincipal String email, @RequestParam(required = false) String mes) {
		return metricasService.getDensidadDistancia(email, mes);
	}

	@GetMapping("/friccion")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Fricción operativa (rechazos y reclamos)",
			description =
					"Pedidos rechazados y reclamos sobre el total de pedidos del local con estado distinto de "
							+ "CANCELADO, con sus porcentajes. Query mes opcional (yyyy-MM); si se omite, all-time.")
	public FriccionResponse getFriccion(
			@AuthenticationPrincipal String email, @RequestParam(required = false) String mes) {
		return metricasService.getFriccion(email, mes);
	}

	@GetMapping("/friccion/reclamos")
	@AutorizadoPara(Rol.LOCAL)
	@Operation(
			summary = "Drill-down de reclamos (métrica de fricción)",
			description =
					"Listado paginado de los reclamos del local (motivo, respuesta del local, estado y cliente) "
							+ "acotado al mismo período que la métrica de fricción. Query mes opcional (yyyy-MM); "
							+ "si se omite, all-time. Paginado de a 10 por defecto.")
	public Page<ReclamoSimpleResponse> getReclamosFriccion(
			@AuthenticationPrincipal String email,
			@RequestParam(required = false) String mes,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return metricasService.getReclamosFriccion(email, mes, PageRequest.of(page, size));
	}
}
