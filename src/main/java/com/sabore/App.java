/*
 * Punto de entrada de la aplicación Spring Boot.
 * Arranca el contexto, escanea componentes bajo com.sabore y excluye el UserDetailsService por defecto (auth solo JWT).
 */
package com.sabore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.data.web.config.EnableSpringDataWebSupport;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
public class App {

	public static void main(String[] args) {
		SpringApplication.run(App.class, args);
	}

}
