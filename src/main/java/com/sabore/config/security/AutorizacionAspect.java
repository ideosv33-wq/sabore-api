/*
 * Aspecto que hace cumplir en runtime la anotación @AutorizadoPara: resuelve el rol del
 * usuario autenticado y rechaza (403) si no coincide con los roles declarados en el endpoint.
 */
package com.sabore.config.security;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;
import com.sabore.usuario.Usuario;
import com.sabore.usuario.UsuarioRepository;

@Aspect
@Component
public class AutorizacionAspect {

	private final UsuarioRepository usuarioRepository;

	public AutorizacionAspect(UsuarioRepository usuarioRepository) {
		this.usuarioRepository = usuarioRepository;
	}

	@Before("@annotation(autorizadoPara)")
	public void verificarAutorizacion(AutorizadoPara autorizadoPara) {
		if (autorizadoPara.publico()) {
			return;
		}

		Rol[] rolesPermitidos = autorizadoPara.value();
		if (rolesPermitidos.length == 0) {
			return;
		}

		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || authentication.getName() == null) {
			throw new AccessDeniedException("Se requiere autenticación para acceder a este recurso.");
		}

		Rol rolUsuario = usuarioRepository.findByEmail(authentication.getName().trim().toLowerCase())
				.map(Usuario::getRol)
				.orElseThrow(() -> new AccessDeniedException("El usuario autenticado no existe."));

		for (Rol rolPermitido : rolesPermitidos) {
			if (rolPermitido == rolUsuario) {
				return;
			}
		}

		throw new AccessDeniedException(
				"El rol " + rolUsuario + " no está autorizado para acceder a este recurso.");
	}
}
