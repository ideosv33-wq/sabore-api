/*
 * Carga categorías globales de catálogo al arrancar si faltan en BD (dev, Compose, jar).
 * En base vacía los ids 1–6 quedan: Carnes, Pastas, Pizzas, Hamburguesas, Ensaladas, Postres.
 */
package com.sabore.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.sabore.model.Categoria;
import com.sabore.repository.CategoriaRepository;

@Component
@Order(1)
public class CategoriaInitializer implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(CategoriaInitializer.class);

	/** Orden fijo: en BD vacía coincide con ids 1–6. */
	static final List<String> CATEGORIAS_INICIALES =
			List.of("Carnes", "Pastas", "Pizzas", "Hamburguesas", "Ensaladas", "Postres");

	private final CategoriaRepository categoriaRepository;

	public CategoriaInitializer(CategoriaRepository categoriaRepository) {
		this.categoriaRepository = categoriaRepository;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (categoriaRepository.count() == 0) {
			for (String nombre : CATEGORIAS_INICIALES) {
				categoriaRepository.save(new Categoria(nombre));
			}
			log.info(
					"Categorías iniciales creadas ({}): {}",
					CATEGORIAS_INICIALES.size(),
					String.join(", ", CATEGORIAS_INICIALES));
			return;
		}
		int creadas = 0;
		for (String nombre : CATEGORIAS_INICIALES) {
			if (!categoriaRepository.existsByNombreIgnoreCase(nombre)) {
				categoriaRepository.save(new Categoria(nombre));
				creadas++;
			}
		}
		if (creadas > 0) {
			log.info("Categorías iniciales añadidas (faltaban en BD): {}", creadas);
		}
	}
}
