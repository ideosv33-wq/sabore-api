/*
 * Builder de Local para tests: nace HABILITADO + DISPONIBLE (listo para operar).
 * build() devuelve la entidad transitoria; withId(...) fija el id por reflexión.
 */
package com.sabore.support;

import java.util.Set;
import java.util.UUID;

import org.springframework.test.util.ReflectionTestUtils;

import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.MetodoPago;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.local.Local;

public final class LocalBuilder {

	private static final String DUMMY_HASH = "$2a$10$dummyhashdummyhashdummyhashdummyhashdummy";

	private String email = "local-" + randomSuffix() + "@test.com";
	private String nombre = "LocalTest";
	private String rut = randomRut();
	private Set<MetodoPago> metodosDePago = Set.of(MetodoPago.EFECTIVO, MetodoPago.MERCADO_PAGO);
	private int rangoKM = 5;
	private float precioKM = 10f;
	private EstadoLocal estaHabilitado = EstadoLocal.HABILITADO;
	private DisponibilidadLocal estaDisponible = DisponibilidadLocal.DISPONIBLE;
	// Mismas coordenadas que ClienteBuilder por defecto: distancia ≈ 0 km.
	private double lat = -34.9011;
	private double lon = -56.1645;
	private Long id;

	public static LocalBuilder unLocal() {
		return new LocalBuilder();
	}

	public LocalBuilder email(String email) {
		this.email = email;
		return this;
	}

	public LocalBuilder nombre(String nombre) {
		this.nombre = nombre;
		return this;
	}

	public LocalBuilder rut(String rut) {
		this.rut = rut;
		return this;
	}

	public LocalBuilder metodosDePago(Set<MetodoPago> metodosDePago) {
		this.metodosDePago = metodosDePago;
		return this;
	}

	public LocalBuilder rangoKM(int rangoKM) {
		this.rangoKM = rangoKM;
		return this;
	}

	public LocalBuilder precioKM(float precioKM) {
		this.precioKM = precioKM;
		return this;
	}

	public LocalBuilder estaHabilitado(EstadoLocal estaHabilitado) {
		this.estaHabilitado = estaHabilitado;
		return this;
	}

	public LocalBuilder estaDisponible(DisponibilidadLocal estaDisponible) {
		this.estaDisponible = estaDisponible;
		return this;
	}

	public LocalBuilder coords(double lat, double lon) {
		this.lat = lat;
		this.lon = lon;
		return this;
	}

	/** Fija el id por reflexión: úsalo en tests unitarios (sin persistir). */
	public LocalBuilder withId(long id) {
		this.id = id;
		return this;
	}

	public Local build() {
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "Rivera", 200, 2, lat, lon);
		Local local = new Local(
				email, DUMMY_HASH, nombre, direccion,
				"Razon Social Test", rut, "BROU", "12345678", metodosDePago, rangoKM, precioKM);
		local.setEstaHabilitado(estaHabilitado);
		local.setEstaDisponible(estaDisponible);
		if (id != null) {
			ReflectionTestUtils.setField(local, "id", id);
		}
		return local;
	}

	private static String randomSuffix() {
		return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
	}

	private static String randomRut() {
		return String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
	}
}
