/*
 * Tests unitarios de ConfigUsuarioService: perfil del cliente autenticado.
 */
package com.sabore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.MetodoPago;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.usuario.ConfigUsuarioService;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.cliente.ClienteResponse;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@SpringBootTest
@Transactional
class ConfigUsuarioServiceTest {

	@Autowired
	private ConfigUsuarioService configUsuarioService;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private LocalRepository localRepository;

	@Test
	void getClienteProfileForOwner_devuelveCupon() {
		Cliente cliente = persistCliente(true);
		cliente.setCupon(75f);
		clienteRepository.save(cliente);

		ClienteResponse response = configUsuarioService.getClienteProfileForOwner(cliente.getEmail());

		assertThat(response.cupon()).isEqualTo(75f);
		assertThat(response.email()).isEqualTo(cliente.getEmail());
	}

	@Test
	void getClienteProfileForOwner_emailDeLocal_lanzaForbidden() {
		Local local = persistLocal();

		assertThatThrownBy(() -> configUsuarioService.getClienteProfileForOwner(local.getEmail()))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void getClienteProfileForOwner_emailInexistente_lanzaNotFound() {
		assertThatThrownBy(() -> configUsuarioService.getClienteProfileForOwner("noexiste@test.com"))
				.isInstanceOf(UsuarioNotFoundException.class);
	}

	private Cliente persistCliente(boolean verificado) {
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
				verificado);
		return clienteRepository.save(cliente);
	}

	private Local persistLocal() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "Rivera", 200, 2);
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
		local.setEstaHabilitado(EstadoLocal.HABILITADO);
		local.setEstaDisponible(DisponibilidadLocal.DISPONIBLE);
		return localRepository.save(local);
	}
}
