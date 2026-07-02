package com.sabore.usuario.administrador;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import com.sabore.enums.EstadoPedido;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.calificacion.CalificacionService;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.Rol;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.pedido.Pedido;
import com.sabore.pedido.PedidoService;
import com.sabore.plato.PlatoService;
import com.sabore.usuario.NotificacionService;
import com.sabore.usuario.Usuario;
import com.sabore.usuario.UsuarioRepository;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;
import com.sabore.util.ImagenArchivoSupport;

@Service
public class AdministradorService {

	private static final String MSG_SOLO_ADMIN = "Solo un administrador puede acceder a este recurso";
	private static final String MSG_NO_BLOQUEAR_ADMIN = "No se puede bloquear un administrador";
	private static final String MSG_ROL_INVALIDO = "Solo se pueden gestionar cuentas de cliente o local";

	private final UsuarioRepository usuarioRepository;
	private final ClienteRepository clienteRepository;
	private final LocalRepository localRepository;
	private final PedidoService pedidoService;
	private final PlatoService platoService;
	private final NotificacionService notificacionService;
	private final ImagenArchivoSupport imagenArchivoSupport;
	private final CalificacionService calificacionService;

	public AdministradorService(
			UsuarioRepository usuarioRepository,
			ClienteRepository clienteRepository,
			LocalRepository localRepository,
			PedidoService pedidoService,
			PlatoService platoService,
			NotificacionService notificacionService,
			ImagenArchivoSupport imagenArchivoSupport,
			CalificacionService calificacionService) {
		this.usuarioRepository = usuarioRepository;
		this.clienteRepository = clienteRepository;
		this.localRepository = localRepository;
		this.pedidoService = pedidoService;
		this.platoService = platoService;
		this.notificacionService = notificacionService;
		this.imagenArchivoSupport = imagenArchivoSupport;
		this.calificacionService = calificacionService;
	}

	@Transactional
	public UsuarioAdministradorItemResponse blockUsuario(
			String principalEmail, Long id, boolean incluirFoto) {
		assertAdministrador(principalEmail);
		Usuario usuario = getUsuarioGestionableOrDeny(id);
		usuario.setEstado(EstadoUsuario.BLOQUEADO);
		usuarioRepository.save(usuario);
		if (usuario instanceof Local local) {
			applyLocalBlockCascade(local);
			notificacionService.notifyLocalBloqueado(local.getEmail());
		}
		else if (usuario instanceof Cliente cliente) {
			List<Pedido> activos = pedidoService.getActivePedidosByClienteId(cliente.getId());
			boolean tienePedidosActivos = !activos.isEmpty();
			pedidoService.rejectActivePedidosByClienteId(cliente.getId());
			notificacionService.notifyClienteBloqueado(cliente.getEmail(), tienePedidosActivos);
		}
		return toItemResponse(usuario, incluirFoto);
	}

	@Transactional
	public UsuarioAdministradorItemResponse unblockUsuario(
			String principalEmail, Long id, boolean incluirFoto) {
		assertAdministrador(principalEmail);
		Usuario usuario = getUsuarioGestionableOrDeny(id);
		usuario.setEstado(EstadoUsuario.HABILITADO);
		usuarioRepository.save(usuario);
		return toItemResponse(usuario, incluirFoto);
	}

	private void applyLocalBlockCascade(Local local) {
		if (local.getEstaDisponible() != DisponibilidadLocal.NO_DISPONIBLE) {
			local.setEstaDisponible(DisponibilidadLocal.NO_DISPONIBLE);
			localRepository.save(local);
		}
		platoService.markAllUnavailableByLocalId(local.getId());

		List<Pedido> activos = pedidoService.getActivePedidosByLocalId(local.getId());

		// Solo se reintegra el cupón de los pedidos EN_ESPERA (aún no aceptados por el local).
		// Los pedidos ENVIADO (ex EN_PREPARACION) ya fueron aceptados y no generan reintegro acá.
		List<Pedido> pendientesDeReintegro = activos.stream()
				.filter(p -> p.getEstadoPedido() == EstadoPedido.EN_ESPERA)
				.toList();

		Map<Long, List<Pedido>> pedidosPorCliente = pendientesDeReintegro.stream()
				.collect(Collectors.groupingBy(p -> p.getCliente().getId()));
		pedidosPorCliente.forEach((clienteId, pedidos) -> {
			float monto = (float) pedidos.stream().mapToDouble(Pedido::getTotal).sum();
			Cliente cliente = pedidos.get(0).getCliente();
			cliente.setCupon(cliente.getCupon() + monto);
			clienteRepository.save(cliente);
			notificacionService.notifyClientePedidosCanceladosPorLocal(cliente.getEmail(), monto);
		});

		pedidoService.rejectActivePedidosByLocalId(local.getId());
	}

	private Usuario getUsuarioGestionableOrDeny(Long id) {
		Usuario usuario = usuarioRepository
				.findById(id)
				.orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado: " + id));
		if (usuario.getRol() == Rol.ADMINISTRADOR) {
			throw new AccessDeniedException(MSG_NO_BLOQUEAR_ADMIN);
		}
		if (usuario.getRol() != Rol.CLIENTE && usuario.getRol() != Rol.LOCAL) {
			throw new AccessDeniedException(MSG_ROL_INVALIDO);
		}
		return usuario;
	}

	private UsuarioAdministradorItemResponse toItemResponse(Usuario usuario, boolean incluirFoto) {
		if (usuario instanceof Cliente cliente) {
			return ClienteAdministradorResponse.from(
					cliente,
					incluirFoto,
					imagenArchivoSupport,
					calificacionService.calificacionGlobalParaCliente(cliente.getId()));
		}
		if (usuario instanceof Local local) {
			return LocalAdministradorResponse.from(
					local,
					incluirFoto,
					imagenArchivoSupport,
					calificacionService.calificacionGlobalParaLocal(local.getId()));
		}
		throw new AccessDeniedException(MSG_ROL_INVALIDO);
	}

	private void assertAdministrador(String principalEmail) {
		String email = principalEmail.trim().toLowerCase(Locale.ROOT);
		Usuario usuario = usuarioRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado: " + email));
		if (usuario.getRol() != Rol.ADMINISTRADOR) {
			throw new AccessDeniedException(MSG_SOLO_ADMIN);
		}
	}
}
