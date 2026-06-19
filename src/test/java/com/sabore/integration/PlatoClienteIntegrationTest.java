/*
 * Tests HTTP del catálogo de platos para cliente: detalle e imagen (GET /cliente/platos).
 */
package com.sabore.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.auth.JwtService;
import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.MetodoPago;
import com.sabore.plato.Plato;
import com.sabore.plato.PlatoRepository;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PlatoClienteIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private PlatoRepository platoRepository;

	@Test
	void getPlatoById_conTokenCliente_returnsDetalle() throws Exception {
		Cliente cliente = persistCliente();
		Local local = persistLocal(EstadoLocal.HABILITADO);
		Plato plato = persistPlato(local, "Milanesa", 250f, true);
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/cliente/platos/" + plato.getId()).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(plato.getId()))
				.andExpect(jsonPath("$.nombre").value("Milanesa"))
				.andExpect(jsonPath("$.imagenUrl").value("/cliente/platos/" + plato.getId() + "/imagen"));
	}

	@Test
	void getPlatoById_platoNoDisponible_returns404() throws Exception {
		Cliente cliente = persistCliente();
		Local local = persistLocal(EstadoLocal.HABILITADO);
		Plato plato = persistPlato(local, "Oculto", 100f, false);
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/cliente/platos/" + plato.getId()).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void getPlatoById_localBloqueado_returns404() throws Exception {
		Cliente cliente = persistCliente();
		Local local = persistLocal(EstadoLocal.BLOQUEADO);
		Plato plato = persistPlato(local, "Milanesa", 250f, true);
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/cliente/platos/" + plato.getId()).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void getPlatoById_localNoDisponible_returns404() throws Exception {
		Cliente cliente = persistCliente();
		Local local = persistLocal(EstadoLocal.HABILITADO, DisponibilidadLocal.NO_DISPONIBLE);
		Plato plato = persistPlato(local, "Milanesa", 250f, true);
		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/cliente/platos/" + plato.getId()).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isNotFound());
	}

	@Test
	void getPlatoById_conTokenLocal_returns403() throws Exception {
		Local local = persistLocal(EstadoLocal.HABILITADO);
		Plato plato = persistPlato(local, "Milanesa", 250f, true);
		String token = jwtService.generateToken(local.getEmail());

		mockMvc.perform(get("/cliente/platos/" + plato.getId()).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isForbidden());
	}

	@Test
	void getPlatoImagen_conImagenAlmacenada_returns200() throws Exception {
		Cliente cliente = persistCliente();
		Local local = persistLocal(EstadoLocal.HABILITADO);
		Plato plato = persistPlato(local, "ConFoto", 300f, true);
		String relativePath = "locales/" + local.getId() + "/platos/" + plato.getId() + ".jpg";
		Path imagePath = Path.of("target/test-uploads").resolve(relativePath);
		Files.createDirectories(imagePath.getParent());
		Files.write(imagePath, minimalJpegBytes());
		plato.setRutaImagen(relativePath);
		platoRepository.save(plato);

		String token = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/cliente/platos/" + plato.getId() + "/imagen")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk());
	}

	private Cliente persistCliente() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		long ci = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 100_000_000L;
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		return clienteRepository.save(new Cliente(
				"cliente-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"Juan",
				"Pérez",
				ci,
				direccion,
				LocalDate.of(1990, 1, 1),
				true));
	}

	private Local persistLocal(EstadoLocal habilitado) {
		return persistLocal(habilitado, DisponibilidadLocal.DISPONIBLE);
	}

	private Local persistLocal(EstadoLocal habilitado, DisponibilidadLocal disponible) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "Rivera", 200, 2);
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

	private Plato persistPlato(Local local, String nombre, float precio, boolean disponible) {
		Plato plato = new Plato(local, nombre, "Descripción de " + nombre, precio);
		plato.setEstaDisponible(disponible);
		return platoRepository.save(plato);
	}

	private static byte[] minimalJpegBytes() {
		return new byte[] {
				(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01,
				(byte) 0xFF, (byte) 0xD9
		};
	}
}
