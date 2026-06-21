/*
 * Tests de ConfigUsuarioService.updateCliente con RoutingAPIsService mockeado.
 */
package com.sabore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.MetodoPago;
import com.sabore.exception.CiYaExisteException;
import com.sabore.usuario.ConfigUsuarioService;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.DireccionRequest;
import com.sabore.usuario.RoutingAPIsService;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.cliente.ClienteResponse;
import com.sabore.usuario.cliente.UpdateClienteRequest;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@SpringBootTest
@Transactional
class ConfigUsuarioServiceUpdateTest {

	@Autowired
	private ConfigUsuarioService configUsuarioService;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private LocalRepository localRepository;

	@MockitoBean
	private RoutingAPIsService routingAPIsService;

	@BeforeEach
	void stubRouting() {
		doNothing().when(routingAPIsService).validarDireccion(any(Direccion.class));
		when(routingAPIsService.geocodificar(any(Direccion.class)))
				.thenReturn(new RoutingAPIsService.Coordenada(-34.9, -56.1, "Centro"));
	}

	@Test
	void updateCliente_soloNombre_persisteCambio() {
		Cliente cliente = persistCliente("Juan", true, 0f);
		UpdateClienteRequest request = new UpdateClienteRequest(null, "Pedro", null, null, null, null);

		ClienteResponse response = configUsuarioService.updateCliente(cliente.getEmail(), request, null);

		assertThat(response.nombre()).isEqualTo("Pedro");
		assertThat(clienteRepository.findById(cliente.getId()).orElseThrow().getNombre()).isEqualTo("Pedro");
	}

	@Test
	void updateCliente_direccion_geocodificaConTomTom() {
		Cliente cliente = persistCliente("Juan", true, 0f);
		DireccionRequest direccionRequest = new DireccionRequest(
				Departamento.MONTEVIDEO, "Pocitos", "Bulevar Artigas", 500, null);
		UpdateClienteRequest request = new UpdateClienteRequest(null, null, null, null, direccionRequest, null);

		configUsuarioService.updateCliente(cliente.getEmail(), request, null);

		verify(routingAPIsService).validarDireccion(any(Direccion.class));
		verify(routingAPIsService).geocodificar(any(Direccion.class));
		Direccion actualizada = clienteRepository.findById(cliente.getId()).orElseThrow().getDireccion();
		assertThat(actualizada.getLat()).isEqualTo(-34.9);
		assertThat(actualizada.getLon()).isEqualTo(-56.1);
		assertThat(actualizada.getLocalidad()).isEqualTo("Pocitos");
	}

	@Test
	void updateCliente_ciDuplicada_lanzaConflict() {
		Cliente existente = persistClienteConCi("Existente", 11111111L);
		Cliente cliente = persistClienteConCi("Otro", 22222222L);
		UpdateClienteRequest request = new UpdateClienteRequest(null, null, null, 11111111L, null, null);

		assertThatThrownBy(() -> configUsuarioService.updateCliente(cliente.getEmail(), request, null))
				.isInstanceOf(CiYaExisteException.class);
		assertThat(clienteRepository.findById(existente.getId()).orElseThrow().getCi()).isEqualTo(11111111L);
	}

	@Test
	void updateCliente_sinCampos_lanzaBadRequest() {
		Cliente cliente = persistCliente("Juan", true, 0f);
		UpdateClienteRequest request = new UpdateClienteRequest(null, null, null, null, null, null);

		assertThatThrownBy(() -> configUsuarioService.updateCliente(cliente.getEmail(), request, null))
				.isInstanceOf(ResponseStatusException.class)
				.extracting(ex -> ((ResponseStatusException) ex).getStatusCode().value())
				.isEqualTo(400);
	}

	@Test
	void updateCliente_emailDeLocal_lanzaForbidden() {
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);
		UpdateClienteRequest request = new UpdateClienteRequest(null, "Nombre", null, null, null, null);

		assertThatThrownBy(() -> configUsuarioService.updateCliente(local.getEmail(), request, null))
				.isInstanceOf(AccessDeniedException.class);
	}

	private Cliente persistCliente(String nombre, boolean verificado, float cupon) {
		long ci = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 90000000L + 10000000L;
		return persistClienteConCi(nombre, ci, verificado, cupon);
	}

	private Cliente persistClienteConCi(String nombre, long ci) {
		return persistClienteConCi(nombre, ci, true, 0f);
	}

	private Cliente persistClienteConCi(String nombre, long ci, boolean verificado, float cupon) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "cliente-usu-" + suffix + "@test.com";
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 1234, 501);
		Cliente cliente = new Cliente(
				email,
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				nombre,
				"Apellido",
				ci,
				direccion,
				LocalDate.of(1990, 5, 15),
				verificado);
		cliente.setCupon(cupon);
		return clienteRepository.save(cliente);
	}

	private Local persistLocal(EstadoLocal habilitado, MetodoPago metodoPago) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1000000000000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		Local local = new Local(
				"local-usu-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"LocalUsu",
				direccion,
				"Razon Social Usu",
				rut,
				"BROU",
				"87654321",
				java.util.Set.of(metodoPago),
				5,
				10f);
		local.setEstaHabilitado(habilitado);
		local.setEstaDisponible(DisponibilidadLocal.DISPONIBLE);
		return localRepository.save(local);
	}
}
