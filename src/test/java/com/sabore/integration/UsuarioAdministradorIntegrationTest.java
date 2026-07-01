/*
 * Tests HTTP de gestión administrativa de clientes y locales.
 */
package com.sabore.integration;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.auth.JwtService;
import com.sabore.calificacion.Calificacion;
import com.sabore.calificacion.CalificacionRepository;
import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.MetodoPago;
import com.sabore.enums.TipoCalificacion;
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
class UsuarioAdministradorIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AdministradorRepository administradorRepository;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private CalificacionRepository calificacionRepository;

	@Test
	void listClientes_incluirFotoTrue_exponeCampoFotoDataUri() throws Exception {
		String adminToken = adminToken();
		Cliente cliente = persistCliente("ConFoto", true, 0f);
		String relativePath = "clientes/" + cliente.getId() + "/avatar.jpg";
		Path imagePath = Path.of("target/test-uploads").resolve(relativePath);
		Files.createDirectories(imagePath.getParent());
		Files.write(imagePath, minimalJpegBytes());
		cliente.setFotoPath(relativePath);
		clienteRepository.save(cliente);

		mockMvc.perform(get("/administradores/clientes")
						.param("incluirFoto", "true")
						.param("id", cliente.getId().toString())
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].fotoDataUri").value(startsWith("data:image/")));
	}

	@Test
	void listClientes_incluirFotoFalse_noExponeFotoDataUri() throws Exception {
		String adminToken = adminToken();
		persistCliente("SinFoto", true, 0f);

		mockMvc.perform(get("/administradores/clientes")
						.param("incluirFoto", "false")
						.param("size", "50")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].fotoDataUri").doesNotExist());
	}

	@Test
	void listClientes_filtrosCombinados() throws Exception {
		String adminToken = adminToken();
		Cliente objetivo = persistCliente("Filtrado", true, 25f);
		persistCliente("Otro", false, 100f);

		mockMvc.perform(get("/administradores/clientes")
						.param("nombre", "Filtrado")
						.param("verificado", "true")
						.param("cuponMin", "20")
						.param("cuponMax", "30")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].id").value(objetivo.getId()))
				.andExpect(jsonPath("$.content[0].nombre").value("Filtrado"));
	}

	@Test
	void listLocales_filtrosCombinados() throws Exception {
		String adminToken = adminToken();
		Local objetivo = persistLocal(EstadoLocal.HABILITADO, MetodoPago.MERCADO_PAGO);
		persistLocal(EstadoLocal.BLOQUEADO, MetodoPago.EFECTIVO);

		mockMvc.perform(get("/administradores/locales")
						.param("estaHabilitado", "HABILITADO")
						.param("metodoPago", "MERCADO_PAGO")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[?(@.id==" + objetivo.getId() + ")]").exists());
	}

	@Test
	void listClientes_incluyeCalificacionGlobal() throws Exception {
		String adminToken = adminToken();
		Cliente cliente = persistCliente("ConCalificacion", true, 0f);
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);
		calificacionRepository.save(new Calificacion(5, "muy bueno", local, cliente, TipoCalificacion.LOCAL_A_CLIENTE));

		mockMvc.perform(get("/administradores/clientes")
						.param("id", cliente.getId().toString())
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].calificacionGlobal").value(5.0))
				.andExpect(jsonPath("$.content[0].cantidadCalificaciones").value(1));
	}

	@Test
	void listLocales_incluyeCalificacionGlobal() throws Exception {
		String adminToken = adminToken();
		Cliente cliente = persistCliente("Calificador", true, 0f);
		Local local = persistLocal(EstadoLocal.HABILITADO, MetodoPago.EFECTIVO);
		calificacionRepository.save(new Calificacion(4, "bien", local, cliente, TipoCalificacion.CLIENTE_A_LOCAL));

		mockMvc.perform(get("/administradores/locales")
						.param("id", local.getId().toString())
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].calificacionGlobal").value(4.0))
				.andExpect(jsonPath("$.content[0].cantidadCalificaciones").value(1));
	}

	@Test
	void bloquearYDesbloquearCliente_devuelveEstadoActualizado() throws Exception {
		String adminToken = adminToken();
		Cliente cliente = persistCliente("Bloqueable", true, 0f);

		mockMvc.perform(put("/administradores/usuarios/{id}/bloquear", cliente.getId())
						.param("incluirFoto", "false")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estado").value("BLOQUEADO"))
				.andExpect(jsonPath("$.rol").value("CLIENTE"));

		mockMvc.perform(put("/administradores/usuarios/{id}/desbloquear", cliente.getId())
						.param("incluirFoto", "false")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estado").value("HABILITADO"));
	}

	@Test
	void bloquearAdministrador_devuelve403() throws Exception {
		String adminToken = adminToken();
		Administrador otro = administradorRepository.save(new Administrador(
				"otro-" + UUID.randomUUID().toString().substring(0, 8) + "@test.com",
				passwordEncoder.encode("Secret1!")));

		mockMvc.perform(put("/administradores/usuarios/{id}/bloquear", otro.getId())
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void listClientes_conTokenCliente_devuelve403() throws Exception {
		Cliente cliente = persistCliente("NoAdmin", true, 0f);
		String clienteToken = jwtService.generateToken(cliente.getEmail());

		mockMvc.perform(get("/administradores/clientes")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + clienteToken))
				.andExpect(status().isForbidden());
	}

	private String adminToken() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "admin-int-" + suffix + "@test.com";
		administradorRepository.save(new Administrador(email, passwordEncoder.encode("Secret1!")));
		return jwtService.generateToken(email);
	}

	private Cliente persistCliente(String nombre, boolean verificado, float cupon) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "cliente-int-" + suffix + "@test.com";
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 1234, 501);
		Cliente cliente = new Cliente(
				email,
				passwordEncoder.encode("Secret1!"),
				nombre,
				"Apellido",
				System.nanoTime() % 1_000_000_000L,
				direccion,
				LocalDate.of(1990, 5, 15),
				verificado);
		cliente.setEstado(EstadoUsuario.HABILITADO);
		cliente.setCupon(cupon);
		return clienteRepository.save(cliente);
	}

	private Local persistLocal(EstadoLocal habilitado, MetodoPago metodoPago) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		Local local = new Local(
				"local-int-" + suffix + "@test.com",
				passwordEncoder.encode("Secret1!"),
				"LocalInt",
				direccion,
				"Razon Social Int",
				rut,
				"BROU",
				"87654321",
				Set.of(metodoPago),
				5,
				10f);
		local.setEstaHabilitado(habilitado);
		local.setEstaDisponible(DisponibilidadLocal.DISPONIBLE);
		local.setEstado(EstadoUsuario.HABILITADO);
		return localRepository.save(local);
	}

	private static byte[] minimalJpegBytes() {
		return new byte[] {
			(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xD9
		};
	}
}
