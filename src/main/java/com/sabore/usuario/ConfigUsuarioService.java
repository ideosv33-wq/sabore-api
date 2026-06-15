/*
 * Servicio de configuración y perfil de cuentas de usuario autenticadas.
 */
package com.sabore.usuario;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.enums.Rol;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteResponse;

@Service
public class ConfigUsuarioService {

	private final UsuarioRepository usuarioRepository;

	public ConfigUsuarioService(UsuarioRepository usuarioRepository) {
		this.usuarioRepository = usuarioRepository;
	}

	@Transactional(readOnly = true)
	public ClienteResponse getClienteProfileForOwner(String principalEmail) {
		Cliente cliente = getClienteByEmailOrDeny(principalEmail);
		return ClienteResponse.from(cliente);
	}

	private Cliente getClienteByEmailOrDeny(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		Usuario usuario = usuarioRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Cliente no encontrado: " + email));
		if (usuario.getRol() != Rol.CLIENTE) {
			throw new AccessDeniedException("Solo un cliente puede acceder a este recurso");
		}
		if (!(usuario instanceof Cliente cliente)) {
			throw new AccessDeniedException("Solo un cliente puede acceder a este recurso");
		}
		return cliente;
	}
}
