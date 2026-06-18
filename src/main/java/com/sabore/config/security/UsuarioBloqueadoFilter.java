/*
 * Filtro servlet que rechaza peticiones autenticadas de cuentas con EstadoUsuario.BLOQUEADO.
 */
package com.sabore.config.security;

import java.io.IOException;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.sabore.enums.EstadoUsuario;
import com.sabore.usuario.Usuario;
import com.sabore.usuario.UsuarioRepository;
import com.sabore.util.ProblemDetailHttpWriter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class UsuarioBloqueadoFilter extends OncePerRequestFilter {

	private static final String DETALLE_CUENTA_BLOQUEADA = "La cuenta está bloqueada";

	private final UsuarioRepository usuarioRepository;
	private final ProblemDetailHttpWriter problemDetailHttpWriter;

	public UsuarioBloqueadoFilter(
			UsuarioRepository usuarioRepository,
			ProblemDetailHttpWriter problemDetailHttpWriter) {
		this.usuarioRepository = usuarioRepository;
		this.problemDetailHttpWriter = problemDetailHttpWriter;
	}

	@Override
	protected void doFilterInternal(
			@NonNull HttpServletRequest request,
			@NonNull HttpServletResponse response,
			@NonNull FilterChain filterChain)
			throws ServletException, IOException {

		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || authentication.getName() == null) {
			filterChain.doFilter(request, response);
			return;
		}

		Optional<Usuario> usuarioOpt = usuarioRepository.findByEmail(
				authentication.getName().trim().toLowerCase());
		if (usuarioOpt.isEmpty() || usuarioOpt.get().getEstado() != EstadoUsuario.BLOQUEADO) {
			filterChain.doFilter(request, response);
			return;
		}

		writeCuentaBloqueada(response);
	}

	private void writeCuentaBloqueada(HttpServletResponse response) throws IOException {
		ProblemDetail detail = ProblemDetail.forStatusAndDetail(
				HttpStatus.FORBIDDEN,
				DETALLE_CUENTA_BLOQUEADA);
		detail.setTitle("Cuenta bloqueada");
		problemDetailHttpWriter.write(response, detail);
	}
}
