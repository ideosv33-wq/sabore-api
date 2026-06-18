/*
 * Tests HTTP del filtro UsuarioBloqueadoFilter: expulsión de sesiones JWT activas.
 */
package com.sabore.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.auth.JwtService;
import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoSolicitud;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.MetodoPago;
import com.sabore.solicitud.Solicitud;
import com.sabore.solicitud.SolicitudRepository;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.administrador.Administrador;
import com.sabore.usuario.administrador.AdministradorRepository;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UsuarioBloqueadoFilterIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private SolicitudRepository solicitudRepository;

	@Autowired
	private AdministradorRepository administradorRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtService jwtService;

	@Test
	void clienteBloqueado_pierdeAccesoConMismoJwt() throws Exception {
		Cliente cliente = persistCliente();
		String clienteToken = jwtService.generateToken(cliente.getEmail());
		String adminToken = adminToken();

		mockMvc.perform(get("/clientes/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteToken))
				.andExpect(status().isOk());

		mockMvc.perform(put("/administradores/usuarios/{id}/bloquear", cliente.getId())
						.param("incluirFoto", "false")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk());

		mockMvc.perform(get("/clientes/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.title").value("Cuenta bloqueada"))
				.andExpect(jsonPath("$.detail").value("La cuenta está bloqueada"));

		mockMvc.perform(put("/administradores/usuarios/{id}/desbloquear", cliente.getId())
						.param("incluirFoto", "false")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk());

		mockMvc.perform(get("/clientes/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteToken))
				.andExpect(status().isOk());
	}

	@Test
	void localBloqueado_pierdeAccesoConMismoJwt() throws Exception {
		Solicitud solicitud = persistSolicitud(EstadoLocal.HABILITADO, EstadoSolicitud.APROBADO);
		Local local = solicitud.getLocal();
		String localToken = jwtService.generateToken(local.getEmail());
		String adminToken = adminToken();

		mockMvc.perform(get("/locales/yo/solicitud").header(HttpHeaders.AUTHORIZATION, "Bearer " + localToken))
				.andExpect(status().isOk());

		mockMvc.perform(put("/administradores/usuarios/{id}/bloquear", local.getId())
						.param("incluirFoto", "false")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk());

		mockMvc.perform(get("/locales/yo/solicitud").header(HttpHeaders.AUTHORIZATION, "Bearer " + localToken))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.title").value("Cuenta bloqueada"));
	}

	private String adminToken() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "admin-filter-" + suffix + "@test.com";
		administradorRepository.save(new Administrador(email, passwordEncoder.encode("Secret1!")));
		return jwtService.generateToken(email);
	}

	private Cliente persistCliente() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "cliente-filter-" + suffix + "@test.com";
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 1234, 501);
		Cliente cliente = new Cliente(
				email,
				passwordEncoder.encode("Secret1!"),
				"Filter",
				"Cliente",
				System.nanoTime() % 1_000_000_000L,
				direccion,
				LocalDate.of(1990, 5, 15),
				true);
		cliente.setEstado(EstadoUsuario.HABILITADO);
		return clienteRepository.save(cliente);
	}

	private Solicitud persistSolicitud(EstadoLocal habilitado, EstadoSolicitud estadoSolicitud) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		Local local = new Local(
				"local-filter-" + suffix + "@test.com",
				passwordEncoder.encode("Secret1!"),
				"LocalFilter",
				direccion,
				"Razon Social Filter",
				rut,
				"BROU",
				"87654321",
				Set.of(MetodoPago.EFECTIVO),
				5,
				10f);
		local.setEstaHabilitado(habilitado);
		local.setEstaDisponible(DisponibilidadLocal.DISPONIBLE);
		local.setEstado(EstadoUsuario.HABILITADO);
		local = localRepository.save(local);
		Solicitud solicitud = new Solicitud(local, "Descripcion de prueba");
		solicitud.setEstado(estadoSolicitud);
		return solicitudRepository.save(solicitud);
	}
}
