/*
 * Servicio de métricas del local autenticado: agregaciones para visualización (mapa de calor de pedidos).
 */
package com.sabore.postventa;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.sabore.enums.EstadoLocal;
import com.sabore.enums.Rol;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.MesInvalidoException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.usuario.Usuario;
import com.sabore.usuario.UsuarioRepository;
import com.sabore.usuario.local.Local;

@Service
public class MetricasService {

	private static final DateTimeFormatter MES_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

	private final MetricasRepository metricasRepository;
	private final UsuarioRepository usuarioRepository;

	public MetricasService(MetricasRepository metricasRepository, UsuarioRepository usuarioRepository) {
		this.metricasRepository = metricasRepository;
		this.usuarioRepository = usuarioRepository;
	}

	@Transactional(readOnly = true)
	public List<MapaPedidosPuntoResponse> getMapaPedidos(String principalEmail, String mes) {
		Local local = getLocalByEmailOrDeny(principalEmail);
		assertLocalOperativo(local);

		YearMonth yearMonth = parseMes(mes);
		LocalDateTime inicioMes = yearMonth.atDay(1).atStartOfDay();
		LocalDateTime finMes = yearMonth.plusMonths(1).atDay(1).atStartOfDay();

		return metricasRepository.findMapaPedidos(local.getId(), inicioMes, finMes).stream()
				.map(this::toPuntoResponse)
				.toList();
	}

	private MapaPedidosPuntoResponse toPuntoResponse(Object[] row) {
		double latitud = ((Number) row[0]).doubleValue();
		double longitud = ((Number) row[1]).doubleValue();
		long cantidad = ((Number) row[2]).longValue();
		return new MapaPedidosPuntoResponse(latitud, longitud, cantidad);
	}

	private YearMonth parseMes(String mes) {
		if (!StringUtils.hasText(mes)) {
			throw new MesInvalidoException("El parámetro mes es obligatorio (formato yyyy-MM)");
		}
		try {
			return YearMonth.parse(mes.trim(), MES_FORMAT);
		} catch (DateTimeParseException ex) {
			throw new MesInvalidoException("Formato de mes inválido; use yyyy-MM (ej. 2026-06)");
		}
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
}
