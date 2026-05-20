/*
 * Filtro servlet que lee Authorization: Bearer, valida el JWT y establece el usuario en el SecurityContext.
 */
package com.sabore.config.security;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.sabore.service.JwtService;
import com.sabore.util.ProblemDetailHttpWriter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private static final SimpleGrantedAuthority DEFAULT_AUTHORITY = new SimpleGrantedAuthority("ROLE_USER");

	private final JwtService jwtService;
	private final ProblemDetailHttpWriter problemDetailHttpWriter;

	public JwtAuthenticationFilter(JwtService jwtService, ProblemDetailHttpWriter problemDetailHttpWriter) {
		this.jwtService = jwtService;
		this.problemDetailHttpWriter = problemDetailHttpWriter;
	}

	@Override
	protected void doFilterInternal(
			@NonNull HttpServletRequest request,
			@NonNull HttpServletResponse response,
			@NonNull FilterChain filterChain)
			throws ServletException, IOException {

		String header = request.getHeader(HttpHeaders.AUTHORIZATION);
		System.out.println(header);
		if (header == null || !header.startsWith("Bearer ")) {
			filterChain.doFilter(request, response);
			return;
		}

		String token = header.substring(7).trim();
		System.out.println(token);
		if (token.isEmpty() || !jwtService.isValid(token)) {
			writeInvalidToken(response);
			return;
		}
		System.out.println(jwtService.isValid(token));

		try {
			String subject = jwtService.extractUsername(token);
			var auth = new UsernamePasswordAuthenticationToken(subject, null, List.of(DEFAULT_AUTHORITY));
			auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
			SecurityContextHolder.getContext().setAuthentication(auth);
		}
		catch (Exception e) {
			writeInvalidToken(response);
			return;
		}

		filterChain.doFilter(request, response);
	}

	private void writeInvalidToken(HttpServletResponse response) throws IOException {
		ProblemDetail detail = ProblemDetail.forStatusAndDetail(
				HttpStatus.UNAUTHORIZED,
				"Token Bearer inválido o caducado.");
		detail.setTitle("No autorizado");
		problemDetailHttpWriter.write(response, detail);
	}
}
