/*
 * Tests del servicio de perfil y disponibilidad operativa del local (CU-L3).
 */
package com.sabore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import java.util.UUID;

import com.sabore.usuario.local.LocalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.usuario.local.LocalResponse;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.FilterSimpleLocalDTO;
import com.sabore.usuario.local.Local;
import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.MetodoPago;
import com.sabore.usuario.local.LocalRepository;

import java.time.LocalDate;

@SpringBootTest
@Transactional
class LocalServiceTest {

	@Autowired
	private LocalService localService;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private ClienteRepository clienteRepository;

	@Test
	void getLocalesForCliente_excluyeLocalesConCuentaBloqueada() {
		Cliente cliente = persistCliente();
		Local habilitado = persistLocal(EstadoLocal.HABILITADO, DisponibilidadLocal.DISPONIBLE);
		Local bloqueado = persistLocal(EstadoLocal.HABILITADO, DisponibilidadLocal.DISPONIBLE);
		bloqueado.setEstado(EstadoUsuario.BLOQUEADO);
		localRepository.save(bloqueado);

		var filtro = new FilterSimpleLocalDTO();
		filtro.setDentroDeAlcance(false);

		var page = localService.getLocalesForCliente(
				cliente.getEmail(), filtro, PageRequest.of(0, 20));

		assertThat(page.getContent()).extracting("id").contains(habilitado.getId());
		assertThat(page.getContent()).extracting("id").doesNotContain(bloqueado.getId());
	}

	@Test
	void getLocalProfileForOwner_returnsEstaDisponible() {
		Local local = persistLocal(EstadoLocal.HABILITADO, DisponibilidadLocal.NO_DISPONIBLE);

		LocalResponse response = localService.getLocalProfileForOwner(local.getEmail());

		assertThat(response.id()).isEqualTo(local.getId());
		assertThat(response.estaDisponible()).isEqualTo(DisponibilidadLocal.NO_DISPONIBLE);
	}

	@Test
	void getLocalProfileForOwner_whenLocalBlocked_stillReturnsProfile() {
		Local local = persistLocal(EstadoLocal.BLOQUEADO, DisponibilidadLocal.NO_DISPONIBLE);

		LocalResponse response = localService.getLocalProfileForOwner(local.getEmail());

		assertThat(response.estaDisponible()).isEqualTo(DisponibilidadLocal.NO_DISPONIBLE);
	}

	@Test
	void activateAvailabilityFromNoDisponible_setsDisponible() {
		Local local = persistLocal(EstadoLocal.HABILITADO, DisponibilidadLocal.NO_DISPONIBLE);

		LocalResponse response = localService.activateAvailabilityForOwner(local.getEmail());

		assertThat(response.estaDisponible()).isEqualTo(DisponibilidadLocal.DISPONIBLE);
		assertThat(reload(local.getId()).getEstaDisponible()).isEqualTo(DisponibilidadLocal.DISPONIBLE);
	}

	@Test
	void activateAvailabilityWhenAlreadyDisponible_isIdempotent() {
		Local local = persistLocal(EstadoLocal.HABILITADO, DisponibilidadLocal.DISPONIBLE);

		LocalResponse response = localService.activateAvailabilityForOwner(local.getEmail());

		assertThat(response.estaDisponible()).isEqualTo(DisponibilidadLocal.DISPONIBLE);
		assertThat(reload(local.getId()).getEstaDisponible()).isEqualTo(DisponibilidadLocal.DISPONIBLE);
	}

	@Test
	void deactivateAvailabilityFromDisponible_setsNoDisponible() {
		Local local = persistLocal(EstadoLocal.HABILITADO, DisponibilidadLocal.DISPONIBLE);

		LocalResponse response = localService.deactivateAvailabilityForOwner(local.getEmail());

		assertThat(response.estaDisponible()).isEqualTo(DisponibilidadLocal.NO_DISPONIBLE);
		assertThat(reload(local.getId()).getEstaDisponible()).isEqualTo(DisponibilidadLocal.NO_DISPONIBLE);
	}

	@Test
	void deactivateAvailabilityWhenAlreadyNoDisponible_isIdempotent() {
		Local local = persistLocal(EstadoLocal.HABILITADO, DisponibilidadLocal.NO_DISPONIBLE);

		LocalResponse response = localService.deactivateAvailabilityForOwner(local.getEmail());

		assertThat(response.estaDisponible()).isEqualTo(DisponibilidadLocal.NO_DISPONIBLE);
		assertThat(reload(local.getId()).getEstaDisponible()).isEqualTo(DisponibilidadLocal.NO_DISPONIBLE);
	}

	@Test
	void activateAvailabilityWhenLocalBlocked_throwsLocalNoHabilitado() {
		Local local = persistLocal(EstadoLocal.BLOQUEADO, DisponibilidadLocal.NO_DISPONIBLE);

		assertThatThrownBy(() -> localService.activateAvailabilityForOwner(local.getEmail()))
				.isInstanceOf(LocalNoHabilitadoException.class);
	}

	@Test
	void deactivateAvailabilityWhenLocalBlocked_throwsLocalNoHabilitado() {
		Local local = persistLocal(EstadoLocal.BLOQUEADO, DisponibilidadLocal.DISPONIBLE);

		assertThatThrownBy(() -> localService.deactivateAvailabilityForOwner(local.getEmail()))
				.isInstanceOf(LocalNoHabilitadoException.class);
	}

	@Test
	void getLocalProfileForOwner_unknownEmail_throwsUsuarioNotFound() {
		assertThatThrownBy(() -> localService.getLocalProfileForOwner("noexiste-" + UUID.randomUUID() + "@test.com"))
				.isInstanceOf(UsuarioNotFoundException.class);
	}

	private Local persistLocal(EstadoLocal habilitado, DisponibilidadLocal disponible) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		direccion.setLat(-34.9011);
		direccion.setLon(-56.1645);
		Local local = new Local(
				"local-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"LocalTest",
				direccion,
				"Razon Social Test",
				rut,
				"BROU",
				"12345678",
				Set.of(MetodoPago.EFECTIVO),
				5,
				10f);
		local.setEstaHabilitado(habilitado);
		local.setEstaDisponible(disponible);
		return localRepository.save(local);
	}

	private Cliente persistCliente() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		long ci = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 100_000_000L;
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		direccion.setLat(-34.9011);
		direccion.setLon(-56.1645);
		Cliente cliente = new Cliente(
				"cliente-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"Juan",
				"Pérez",
				ci,
				direccion,
				LocalDate.of(1990, 1, 1),
				true);
		return clienteRepository.save(cliente);
	}

	private Local reload(Long id) {
		return localRepository.findById(id).orElseThrow();
	}
}
