/*
 * Herramienta (no es un test de la suite): genera el DDL baseline de PostgreSQL a partir del
 * mapeo de entidades, aplicando el mismo dialecto y estrategias de nombres que usa Spring Boot
 * en runtime, para que Hibernate `validate` acepte el esquema versionado en Flyway.
 *
 * Uso: ./mvnw -B -ntp test -Dtest=SchemaBaselineGenerator -Djacoco.skip=true
 * Salida: target/baseline-generado.sql (revisar y copiar a db/migration/V1__baseline.sql).
 *
 * No lleva sufijo *Test para quedar fuera de la ejecución normal de la suite; solo corre
 * cuando se lo selecciona explícitamente con -Dtest.
 */
package com.sabore.tools;

import org.hibernate.SessionFactory;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.Test;

import com.sabore.calificacion.Calificacion;
import com.sabore.categoria.Categoria;
import com.sabore.pedido.ItemPedido;
import com.sabore.pedido.Pedido;
import com.sabore.plato.Plato;
import com.sabore.postventa.Favorito;
import com.sabore.postventa.Reclamo;
import com.sabore.promocion.Promocion;
import com.sabore.solicitud.Solicitud;
import com.sabore.solicitud.SolicitudImagen;
import com.sabore.usuario.CodigoVerificacion;
import com.sabore.usuario.Usuario;
import com.sabore.usuario.administrador.Administrador;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.local.Local;

class SchemaBaselineGenerator {

	private static final Class<?>[] ENTIDADES = {
			Usuario.class,
			Cliente.class,
			Local.class,
			Administrador.class,
			CodigoVerificacion.class,
			Categoria.class,
			Plato.class,
			Promocion.class,
			Pedido.class,
			ItemPedido.class,
			Solicitud.class,
			SolicitudImagen.class,
			Reclamo.class,
			Favorito.class,
			Calificacion.class,
	};

	@Test
	void generarBaseline() {
		StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
				.applySetting("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect")
				.applySetting("hibernate.implicit_naming_strategy",
						"org.springframework.boot.hibernate.SpringImplicitNamingStrategy")
				.applySetting("hibernate.physical_naming_strategy",
						"org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy")
				.applySetting("hibernate.boot.allow_jdbc_metadata_access", "false")
				.applySetting("jakarta.persistence.schema-generation.database.action", "none")
				.applySetting("jakarta.persistence.schema-generation.scripts.action", "create")
				.applySetting("jakarta.persistence.schema-generation.scripts.create-target",
						"target/baseline-generado.sql")
				.build();

		try {
			MetadataSources sources = new MetadataSources(registry);
			for (Class<?> entidad : ENTIDADES) {
				sources.addAnnotatedClass(entidad);
			}
			Metadata metadata = sources.buildMetadata();

			// El script se escribe durante el bootstrap por las propiedades schema-generation.scripts.
			try (SessionFactory sessionFactory = metadata.buildSessionFactory()) {
				System.out.println("Baseline generado en: target/baseline-generado.sql");
			}
		}
		finally {
			StandardServiceRegistryBuilder.destroy(registry);
		}
	}
}
