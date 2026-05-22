/*
 * Permite deserializar partes multipart JSON (p. ej. datos) enviadas como application/octet-stream
 * por Swagger UI o curl sin ;type=application/json.
 */
package com.sabore.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.fasterxml.jackson.databind.json.JsonMapper;

@Configuration
public class MultipartJsonRequestPartConfig implements WebMvcConfigurer {

	private final JsonMapper jsonMapper;

	public MultipartJsonRequestPartConfig(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	@Override
	public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
		for (HttpMessageConverter<?> converter : converters) {
			if (converter instanceof MappingJackson2HttpMessageConverter jackson) {
				jackson.setObjectMapper(jsonMapper);
				List<MediaType> mediaTypes = new ArrayList<>(jackson.getSupportedMediaTypes());
				if (!mediaTypes.contains(MediaType.APPLICATION_OCTET_STREAM)) {
					mediaTypes.add(MediaType.APPLICATION_OCTET_STREAM);
					jackson.setSupportedMediaTypes(mediaTypes);
				}
			}
		}
	}
}
