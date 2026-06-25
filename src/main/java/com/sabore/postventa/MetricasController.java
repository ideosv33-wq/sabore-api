/*
 * Controlador REST de métricas del local autenticado: mapa de calor de pedidos entregados.
 */
package com.sabore.postventa;

import java.util.List;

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
					"Agrupa pedidos ENTREGADOS del mes por cuadrante geográfico "
							+ "(lat/lon truncados a 3 decimales, ~110 m). Query mes obligatorio: yyyy-MM.")
	public List<MapaPedidosPuntoResponse> getMapaPedidos(
			@AuthenticationPrincipal String email, @RequestParam String mes) {
		return metricasService.getMapaPedidos(email, mes);
	}
}
