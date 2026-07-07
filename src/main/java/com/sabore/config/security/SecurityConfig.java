/*
 * Configuración de Spring Security: cadena de filtros JWT, bloqueo de locales y reglas HTTP.
 */
package com.sabore.config.security;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.sabore.config.CorsProperties;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			JwtAuthenticationFilter jwtAuthenticationFilter,
			UsuarioBloqueadoFilter usuarioBloqueadoFilter,
			LocalBloqueadoFilter localBloqueadoFilter,
			RestAuthenticationEntryPoint authenticationEntryPoint,
			RestAccessDeniedHandler deniedHandler,
			RolAdministradorAuthorizationManager actuatorAdminAuthorizationManager,
			CorsConfigurationSource corsConfigurationSource)
			throws Exception {

		http.csrf(AbstractHttpConfigurer::disable);
		http.cors(c -> c.configurationSource(corsConfigurationSource));
		http.headers(headers -> headers
				.contentTypeOptions(Customizer.withDefaults())
				.frameOptions(frame -> frame.deny()));
		http.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
		http.authorizeHttpRequests(auth -> auth
				.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
				// Actuator: health público (para el healthcheck de Docker); el resto sólo ADMINISTRADOR.
				.requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
				.requestMatchers("/actuator/**").access(actuatorAdminAuthorizationManager)
				.requestMatchers(HttpMethod.POST, "/login", "/login-local", "/login-admin").permitAll()
				.requestMatchers(HttpMethod.POST, "/clientes").permitAll()
				.requestMatchers(HttpMethod.GET, "/locales/*/foto").permitAll()
				.requestMatchers(HttpMethod.PATCH, "/locales/password", "/locales/password/recovery").permitAll()
				.requestMatchers(HttpMethod.PATCH, "/clientes/yo/password", "/clientes/yo/password/recovery").permitAll()
				.requestMatchers(HttpMethod.POST, "/cliente/plato").permitAll()
				.requestMatchers("/clientes/**", "/cliente/**", "/locales/**", "/administradores/**", "/categorias",
						"/categorias/**")
				.authenticated()
				.anyRequest().permitAll());
		http.formLogin(AbstractHttpConfigurer::disable);
		http.httpBasic(AbstractHttpConfigurer::disable);
		http.exceptionHandling(ex -> ex
				.authenticationEntryPoint(authenticationEntryPoint)
				.accessDeniedHandler(deniedHandler));
		http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
		http.addFilterAfter(usuarioBloqueadoFilter, JwtAuthenticationFilter.class);
		http.addFilterAfter(localBloqueadoFilter, UsuarioBloqueadoFilter.class);
		return http.build();
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource(CorsProperties corsProperties) {
		CorsConfiguration configuration = new CorsConfiguration();
		List<String> origins = corsProperties.allowedOriginList();
		if (!origins.isEmpty()) {
			configuration.setAllowedOrigins(origins);
		}
		List<String> originPatterns = corsProperties.allowedOriginPatternList();
		if (!originPatterns.isEmpty()) {
			configuration.setAllowedOriginPatterns(originPatterns);
		}
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
		configuration.setAllowCredentials(false);
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);
		return source;
	}
}