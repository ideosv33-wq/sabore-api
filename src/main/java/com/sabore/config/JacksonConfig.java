/*
 * Configuración de Jackson: registra el bean ObjectMapper usado por la API y los manejadores JSON de seguridad.
 */
package com.sabore.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.fasterxml.jackson.databind.ObjectMapper;

@Configuration
public class JacksonConfig {

	/**
	 * Bean explícito: Spring Boot 4 no siempre registra {@code ObjectMapper}, pero
	 * los manejadores JSON de seguridad lo necesitan inyectado.
	 */
	@Bean
	@Primary
	public ObjectMapper objectMapper() {
		return new ObjectMapper();
	}
}
