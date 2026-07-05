/*
 * AuthorizationManager que autoriza sólo a usuarios con rol ADMINISTRADOR. Se usa para
 * proteger los endpoints de Actuator distintos de /actuator/health (info, etc.), que no
 * pasan por @AutorizadoPara. Resuelve el rol desde la BD igual que AutorizacionAspect.
 */
package com.sabore.config.security;

import java.util.function.Supplier;

import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

import com.sabore.enums.Rol;
import com.sabore.usuario.Usuario;
import com.sabore.usuario.UsuarioRepository;

@Component
public class RolAdministradorAuthorizationManager
		implements AuthorizationManager<RequestAuthorizationContext> {

	private final UsuarioRepository usuarioRepository;

	public RolAdministradorAuthorizationManager(UsuarioRepository usuarioRepository) {
		this.usuarioRepository = usuarioRepository;
	}

	@Override
	public AuthorizationResult authorize(
			Supplier<? extends Authentication> authentication,
			RequestAuthorizationContext context) {

		Authentication auth = authentication.get();
		if (auth == null || !auth.isAuthenticated() || auth.getName() == null) {
			return new AuthorizationDecision(false);
		}

		boolean esAdministrador = usuarioRepository.findByEmail(auth.getName().trim().toLowerCase())
				.map(Usuario::getRol)
				.filter(rol -> rol == Rol.ADMINISTRADOR)
				.isPresent();

		return new AuthorizationDecision(esAdministrador);
	}
}
