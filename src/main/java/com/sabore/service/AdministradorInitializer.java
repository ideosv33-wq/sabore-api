/*
 * Crea el administrador id=1 al arrancar si la base no tiene usuarios (Compose, dev local o jar).
 */
package com.sabore.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.sabore.config.AdminProperties;
import com.sabore.model.Administrador;
import com.sabore.repository.AdministradorRepository;
import com.sabore.repository.UsuarioRepository;

@Component
@Order(0)
public class AdministradorInitializer implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(AdministradorInitializer.class);

	private final UsuarioRepository usuarioRepository;
	private final AdministradorRepository administradorRepository;
	private final PasswordEncoder passwordEncoder;
	private final AdminProperties adminProperties;

	public AdministradorInitializer(
			UsuarioRepository usuarioRepository,
			AdministradorRepository administradorRepository,
			PasswordEncoder passwordEncoder,
			AdminProperties adminProperties) {
		this.usuarioRepository = usuarioRepository;
		this.administradorRepository = administradorRepository;
		this.passwordEncoder = passwordEncoder;
		this.adminProperties = adminProperties;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (usuarioRepository.count() > 0) {
			return;
		}
		String email = adminProperties.getEmail().trim().toLowerCase();
		Administrador administrador = new Administrador(email, passwordEncoder.encode(adminProperties.getInitialPassword()));
		administrador.setDebeCambiarContrasena(true);
		administradorRepository.save(administrador);
		log.info("Administrador inicial creado (id=1 esperado): {}", email);
	}
}
