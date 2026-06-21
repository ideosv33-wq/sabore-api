/*
 * Builder de Cliente para tests: defaults válidos + overrides fluidos.
 * build() devuelve la entidad transitoria (para persistir en integración);
 * withId(...) fija el id por reflexión (para tests unitarios con mocks).
 */
package com.sabore.support;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.test.util.ReflectionTestUtils;

import com.sabore.enums.Departamento;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.cliente.Cliente;

public final class ClienteBuilder {

	// Hash bcrypt ficticio: nunca se valida contra password en estos tests.
	private static final String DUMMY_HASH = "$2a$10$dummyhashdummyhashdummyhashdummyhashdummy";

	private String email = "cliente-" + randomSuffix() + "@test.com";
	private String nombre = "Juan";
	private String apellido = "Pérez";
	private Long ci = randomCi();
	private LocalDate fechaNacimiento = LocalDate.of(1990, 1, 1);
	private boolean verificado = true;
	private float cupon = 0f;
	private double lat = -34.9011;
	private double lon = -56.1645;
	private Long id;

	public static ClienteBuilder unCliente() {
		return new ClienteBuilder();
	}

	public ClienteBuilder email(String email) {
		this.email = email;
		return this;
	}

	public ClienteBuilder nombre(String nombre) {
		this.nombre = nombre;
		return this;
	}

	public ClienteBuilder apellido(String apellido) {
		this.apellido = apellido;
		return this;
	}

	public ClienteBuilder ci(long ci) {
		this.ci = ci;
		return this;
	}

	public ClienteBuilder fechaNacimiento(LocalDate fechaNacimiento) {
		this.fechaNacimiento = fechaNacimiento;
		return this;
	}

	public ClienteBuilder verificado(boolean verificado) {
		this.verificado = verificado;
		return this;
	}

	public ClienteBuilder cupon(float cupon) {
		this.cupon = cupon;
		return this;
	}

	public ClienteBuilder coords(double lat, double lon) {
		this.lat = lat;
		this.lon = lon;
		return this;
	}

	/** Fija el id por reflexión: úsalo en tests unitarios (sin persistir). */
	public ClienteBuilder withId(long id) {
		this.id = id;
		return this;
	}

	public Cliente build() {
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1, lat, lon);
		Cliente cliente = new Cliente(email, DUMMY_HASH, nombre, apellido, ci, direccion, fechaNacimiento, verificado);
		cliente.setCupon(cupon);
		if (id != null) {
			ReflectionTestUtils.setField(cliente, "id", id);
		}
		return cliente;
	}

	private static String randomSuffix() {
		return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
	}

	private static long randomCi() {
		return Math.abs(UUID.randomUUID().getMostSignificantBits()) % 100_000_000L;
	}
}
