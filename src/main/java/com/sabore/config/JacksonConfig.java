/*
 * Configuración de Jackson: ObjectMapper con fechas en formato dd/MM/yyyy (API en español).
 */
package com.sabore.config;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;

@Configuration
public class JacksonConfig {

	/** Zona horaria canónica de la aplicación (persistencia, serialización y lógica de negocio). */
	public static final ZoneId ZONA_APP = ZoneId.of("America/Montevideo");

	/** Formato de fecha para la API (día/mes/año). */
	public static final DateTimeFormatter FECHA_API = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	/** Formato de fecha y hora para marcas de tiempo en la API. */
	public static final DateTimeFormatter FECHA_HORA_API = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

	/**
	 * Bean explícito: Spring Boot 4 no siempre registra {@code ObjectMapper}, pero
	 * los manejadores JSON de seguridad lo necesitan inyectado.
	 */
	private static SimpleModule saboreDateModule() {
		SimpleModule dateModule = new SimpleModule("SaboreApiDates");
		dateModule.addSerializer(LocalDate.class, new LocalDateSerializer(FECHA_API));
		dateModule.addDeserializer(LocalDate.class, new LocalDateDeserializer(FECHA_API));
		dateModule.addSerializer(Instant.class, new InstantApiSerializer());
		return dateModule;
	}

	@Bean
	@Primary
	public JsonMapper objectMapper() {
		return JsonMapper.builder()
				.addModule(saboreDateModule())
				.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
				.build();
	}
}
