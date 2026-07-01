/*
 * Alta, modificación, baja y consulta de calificaciones cliente → local.
 */
package com.sabore.calificacion;

import com.sabore.enums.*;
import com.sabore.exception.*;
import com.sabore.pedido.PedidoRepository;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CalificacionService {

	private static final TipoCalificacion TIPO_CLIENTE_A_LOCAL = TipoCalificacion.CLIENTE_A_LOCAL;
	private static final TipoCalificacion TIPO_LOCAL_A_CLIENTE = TipoCalificacion.LOCAL_A_CLIENTE;

	private final CalificacionRepository calificacionRepository;
	private final LocalRepository localRepository;
	private final ClienteRepository clienteRepository;
	private final PedidoRepository pedidoRepository;
	@Value("${app.base-url}")
	private String baseUrl;

	public CalificacionService(CalificacionRepository calificacionRepository,
			LocalRepository localRepository,
			ClienteRepository clienteRepository,
			PedidoRepository pedidoRepository) {
		this.calificacionRepository = calificacionRepository;
		this.localRepository = localRepository;
		this.clienteRepository = clienteRepository;
		this.pedidoRepository = pedidoRepository;
	}

	public CalificacionResponse calificarLocal(NewCalificacionDTO newCalificacionDTO, String emailCliente,
			Long idLocal) {

		if (calificacionRepository.existeCalificacionClienteALocal(emailCliente, idLocal, TIPO_CLIENTE_A_LOCAL)) {
			throw new ClienteYaCalificoEseLocal("el cliente ya tiene una calificacion en ese local");
		}

		Local local = localRepository.findById(idLocal)
				.orElseThrow(() -> new LocalNotFoundException("Local no encontrado"));
		Cliente cliente = clienteRepository.findByEmail(emailCliente)
				.orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado"));

		if (cliente.getEstado() == EstadoUsuario.BLOQUEADO)
			throw new UsuarioBloqueadoException("El usuario está bloqueado");

		if (local.getEstaHabilitado() == EstadoLocal.BLOQUEADO)
			throw new LocalNoHabilitadoException("El local no está habilitado");

		if (!pedidoRepository.clienteTienePedidoEntregadoLocal(cliente.getId(), local.getId(),
				EstadoPedido.ENTREGADO))
			throw new PedidoEntregadoNotFoundException("cliente no tiene pedidos en el local, no puede calificarlo");

		Calificacion nuevaCalificacion = new Calificacion(
				newCalificacionDTO.puntaje(),
				newCalificacionDTO.comentario(),
				local,
				cliente,
				TIPO_CLIENTE_A_LOCAL);

		calificacionRepository.save(nuevaCalificacion);

		return new CalificacionResponse("Calificacion creada con exito");
	}

	public CalificacionResponse modificarCalificacion(UpdateCalificacionDTO calificacionDTO, String email,
			Integer idCalificacion) {

		Calificacion calificacion = calificacionRepository.findById(idCalificacion)
				.orElseThrow(() -> new CalificacionNotFoundException("Calificacion no es valida o no existe."));

		validarCalificacion(calificacion, email);
		validarClienteYLocal(email, calificacion);

		calificacion.setValor(calificacionDTO.puntaje());
		calificacion.setDescripcion(calificacionDTO.comentario());

		calificacionRepository.save(calificacion);

		return new CalificacionResponse("Calificacion modificada con exito");
	}

	public void eliminarCalificacion(String email, Integer idCalificacion) {

		Calificacion calificacion = calificacionRepository.findById(idCalificacion)
				.orElseThrow(() -> new CalificacionNotFoundException("Calificacion no encontrada o no existe."));

		validarCalificacion(calificacion, email);
		validarClienteYLocal(email, calificacion);

		calificacionRepository.delete(calificacion);
	}

	public List<CalificacionLocalDTO> listarCalificacionesALocal(Long idLocal, CalificacionOrdenamiento ordenamiento, int page, int size) {
		if (!localRepository.existsById(idLocal))
			throw new LocalNotFoundException("Local no encontrado");

		Sort sort = switch (ordenamiento) {
			case VALOR_ASC -> Sort.by(Sort.Direction.ASC, "valor");
			case VALOR_DESC -> Sort.by(Sort.Direction.DESC, "valor");
			case FECHA_ASC -> Sort.by(Sort.Direction.ASC, "fecha");
			case FECHA_DESC -> Sort.by(Sort.Direction.DESC, "fecha");
			case null -> Sort.unsorted();
		};

		Pageable pageable = PageRequest.of(page, size, sort);

		return calificacionRepository.findByLocalIdAndTipo(idLocal, TIPO_CLIENTE_A_LOCAL, pageable)
				.stream()
				.map(c -> new CalificacionLocalDTO(
						c.getId(),
						c.getValor(),
						c.getDescripcion(),
						c.getFecha(),
						c.getCliente().getId(),
						c.getCliente().getNombre(),
						c.getLocal().getId(),
						c.getLocal().getNombre(),
						c.getTipo(),
						c.getTipo() == TIPO_LOCAL_A_CLIENTE
								? baseUrl + "/locales/" + c.getLocal().getId() + "/foto"
								: baseUrl + "/clientes/" + c.getCliente().getId() + "/foto"))
				.collect(Collectors.toList());
	}

	public CalificacionLocalDTO obtenerCalificacion(Integer idCalificacion) {
		return calificacionRepository.findById(idCalificacion)
				.map(c -> new CalificacionLocalDTO(
						c.getId(),
						c.getValor(),
						c.getDescripcion(),
						c.getFecha(),
						c.getCliente().getId(),
						c.getCliente().getNombre(),
						c.getLocal().getId(),
						c.getLocal().getNombre(),
						c.getTipo(),
						c.getTipo() == TIPO_LOCAL_A_CLIENTE
								? baseUrl + "/locales/" + c.getLocal().getId() + "/foto"
								: baseUrl + "/clientes/" + c.getCliente().getId() + "/foto"))
				.orElseThrow(() -> new CalificacionNotFoundException("Calificacion no encontrada"));
	}


	public CalificacionResponse calificarCliente(NewCalificacionDTO newCalificacionDTO, String emailLocal,
											   Long idCliente) {

		if (calificacionRepository.existeCalificacionLocalACliente(emailLocal, idCliente, TIPO_LOCAL_A_CLIENTE)) {
			throw new ClienteYaCalificoEseLocal("el local califico a ese cliente");
		}

		Local local = localRepository.findByEmail(emailLocal)
				.orElseThrow(() -> new LocalNotFoundException("Local no encontrado"));
		Cliente cliente = clienteRepository.findById(idCliente)
				.orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado"));

		if (cliente.getEstado() == EstadoUsuario.BLOQUEADO)
			throw new UsuarioBloqueadoException("El usuario está bloqueado");

		if (local.getEstaHabilitado() == EstadoLocal.BLOQUEADO)
			throw new LocalNoHabilitadoException("El local no está habilitado");

		if (!pedidoRepository.clienteTienePedidoEntregadoLocal(cliente.getId(), local.getId(),
				EstadoPedido.ENTREGADO))
			throw new PedidoEntregadoNotFoundException("cliente no tiene pedidos en el local, no puede calificarlo");

		Calificacion nuevaCalificacion = new Calificacion(
				newCalificacionDTO.puntaje(),
				newCalificacionDTO.comentario(),
				local,
				cliente,
				TIPO_LOCAL_A_CLIENTE);

		calificacionRepository.save(nuevaCalificacion);

		return new CalificacionResponse("Calificacion creada con exito");
	}

	public CalificacionGlobalResponse obtenerCalificacionGlobalLocal(String emailLocal) {
		Local local = localRepository.findByEmail(emailLocal)
				.orElseThrow(() -> new LocalNotFoundException("Local no encontrado"));
		return calificacionGlobalParaLocal(local.getId());
	}

	public CalificacionGlobalResponse obtenerCalificacionGlobalCliente(String emailCliente) {
		Cliente cliente = clienteRepository.findByEmail(emailCliente)
				.orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado"));
		return calificacionGlobalParaCliente(cliente.getId());
	}

	public CalificacionGlobalResponse calificacionGlobalParaLocal(Long localId) {
		Double promedio = calificacionRepository.promedioCalificacionLocal(localId, TIPO_CLIENTE_A_LOCAL);
		long cantidad = calificacionRepository.countByLocalIdAndTipo(localId, TIPO_CLIENTE_A_LOCAL);
		return toCalificacionGlobal(promedio, cantidad);
	}

	public CalificacionGlobalResponse calificacionGlobalParaCliente(Long clienteId) {
		Double promedio = calificacionRepository.promedioCalificacionCliente(clienteId, TIPO_LOCAL_A_CLIENTE);
		long cantidad = calificacionRepository.countByClienteIdAndTipo(clienteId, TIPO_LOCAL_A_CLIENTE);
		return toCalificacionGlobal(promedio, cantidad);
	}

	public Map<Long, CalificacionGlobalResponse> calificacionGlobalPorLocalIds(Collection<Long> ids) {
		if (ids == null || ids.isEmpty()) {
			return Collections.emptyMap();
		}
		Map<Long, CalificacionGlobalResponse> resultado = new HashMap<>();
		for (Object[] row : calificacionRepository.promediosLocalesPorIds(ids, TIPO_CLIENTE_A_LOCAL)) {
			Long id = (Long) row[0];
			Double promedio = row[1] != null ? ((Number) row[1]).doubleValue() : null;
			long cantidad = ((Number) row[2]).longValue();
			resultado.put(id, toCalificacionGlobal(promedio, cantidad));
		}
		return resultado;
	}

	public Map<Long, CalificacionGlobalResponse> calificacionGlobalPorClienteIds(Collection<Long> ids) {
		if (ids == null || ids.isEmpty()) {
			return Collections.emptyMap();
		}
		Map<Long, CalificacionGlobalResponse> resultado = new HashMap<>();
		for (Object[] row : calificacionRepository.promediosClientesPorIds(ids, TIPO_LOCAL_A_CLIENTE)) {
			Long id = (Long) row[0];
			Double promedio = row[1] != null ? ((Number) row[1]).doubleValue() : null;
			long cantidad = ((Number) row[2]).longValue();
			resultado.put(id, toCalificacionGlobal(promedio, cantidad));
		}
		return resultado;
	}

	public CalificacionGlobalResponse calificacionGlobalVacia() {
		return toCalificacionGlobal(null, 0L);
	}

	private CalificacionGlobalResponse toCalificacionGlobal(Double promedio, long cantidad) {
		double calificacionGlobal = promedio == null ? 0.0 : Math.round(promedio * 10.0) / 10.0;
		return new CalificacionGlobalResponse(calificacionGlobal, cantidad);
	}

	public List<CalificacionLocalDTO> listarCalificacionesACliente(Long idCliente, CalificacionOrdenamiento ordenamiento, int page, int size) {
		if (!clienteRepository.existsById(idCliente))
			throw new UsuarioNotFoundException("Cliente no encontrado");

		Sort sort = switch (ordenamiento) {
			case VALOR_ASC -> Sort.by(Sort.Direction.ASC, "valor");
			case VALOR_DESC -> Sort.by(Sort.Direction.DESC, "valor");
			case FECHA_ASC -> Sort.by(Sort.Direction.ASC, "fecha");
			case FECHA_DESC -> Sort.by(Sort.Direction.DESC, "fecha");
			case null -> Sort.unsorted();
		};

		Pageable pageable = PageRequest.of(page, size, sort);

		return calificacionRepository.findByClienteIdAndTipo(idCliente, TIPO_LOCAL_A_CLIENTE, pageable).stream()
				.map(c -> new CalificacionLocalDTO(
						c.getId(),
						c.getValor(),
						c.getDescripcion(),
						c.getFecha(),
						c.getCliente().getId(),
						c.getCliente().getNombre(),
						c.getLocal().getId(),
						c.getLocal().getNombre(),
						c.getTipo(),
						c.getTipo() == TIPO_LOCAL_A_CLIENTE
								? baseUrl + "/locales/" + c.getLocal().getId() + "/foto"
								: baseUrl + "/clientes/" + c.getCliente().getId() + "/foto"))
				.collect(Collectors.toList());
	}

	private void validarCalificacion(Calificacion calificacion, String email) {
		if (calificacion.getTipo() == TIPO_CLIENTE_A_LOCAL) {
			if (!calificacion.getCliente().getEmail().equals(email))
				throw new CalificacionNoPerteneceACliente("calificacion pertenece a otro cliente");
		}
		else if (calificacion.getTipo() == TIPO_LOCAL_A_CLIENTE) {
			if (!calificacion.getLocal().getEmail().equals(email))
				throw new CalificacionNoPerteneceACliente("calificacion pertenece a otro local");
		}
		else {
			throw new CalificacionNotFoundException("Calificacion no es valida o no existe.");
		}
	}

	private void validarClienteYLocal(String emailCliente, Calificacion calificacion) {

		if (calificacion.getLocal().getEstaHabilitado() == EstadoLocal.BLOQUEADO)
			throw new LocalNoHabilitadoException("El local no está habilitado");

		if (calificacion.getCliente().getEstado() == EstadoUsuario.BLOQUEADO)
			throw new UsuarioBloqueadoException("El usuario está bloqueado");
	}
}
