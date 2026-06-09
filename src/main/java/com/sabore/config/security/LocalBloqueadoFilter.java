/*
 * Filtro servlet que bloquea operaciones de locales con EstadoLocal.BLOQUEADO,
 * salvo GET /locales/yo/solicitud (consulta de estado de habilitación).
 */
package com.sabore.config.security;

import java.io.IOException;
import java.util.Optional;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.sabore.enums.EstadoLocal;
import com.sabore.usuario.Usuario;
import com.sabore.usuario.UsuarioRepository;
import com.sabore.usuario.local.Local;
import com.sabore.util.ProblemDetailHttpWriter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class LocalBloqueadoFilter extends OncePerRequestFilter {

	private static final String RUTA_ESTADO_SOLICITUD = "/locales/yo/solicitud";

	private final UsuarioRepository usuarioRepository;
	private final ProblemDetailHttpWriter problemDetailHttpWriter;

	public LocalBloqueadoFilter(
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
		if (usuarioOpt.isEmpty() || !(usuarioOpt.get() instanceof Local)) {
			filterChain.doFilter(request, response);
			return;
		}

		Local local = (Local) usuarioOpt.get();
		if (local.getEstaHabilitado() != EstadoLocal.BLOQUEADO) {
			filterChain.doFilter(request, response);
			return;
		}

		if (isConsultaEstadoSolicitud(request)) {
			filterChain.doFilter(request, response);
			return;
		}

		writeLocalNoHabilitado(response);
	}

	private boolean isConsultaEstadoSolicitud(HttpServletRequest request) {
		return HttpMethod.GET.matches(request.getMethod())
				&& RUTA_ESTADO_SOLICITUD.equals(request.getRequestURI());
	}

	private void writeLocalNoHabilitado(HttpServletResponse response) throws IOException {
		ProblemDetail detail = ProblemDetail.forStatusAndDetail(
				HttpStatus.FORBIDDEN,
				"El local no está habilitado para realizar esta operación");
		detail.setTitle("Local no habilitado");
		problemDetailHttpWriter.write(response, detail);
	}
}
