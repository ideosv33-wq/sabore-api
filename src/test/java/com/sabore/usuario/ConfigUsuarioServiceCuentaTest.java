/*
 * Tests de integración de ConfigUsuarioService: campos restantes de updateCliente
 * (password, apellido, fechaNacimiento, cambio de ci e imagen) y flujos de cuenta
 * (recoverPass y updatePass). NotificacionService mockeado con @MockitoBean.
 */
package com.sabore.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.enums.Departamento;
import com.sabore.exception.CodigoExpiradoException;
import com.sabore.exception.CodigoInvalidoException;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.cliente.UpdateClienteRequest;

@SpringBootTest
@Transactional
class ConfigUsuarioServiceCuentaTest {

	private static final String DUMMY_HASH = "$2a$10$dummyhashdummyhashdummyhashdummyhashdummy";

	@Autowired
	private ConfigUsuarioService configUsuarioService;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private CodigoActivacionRepository codigoActivacionRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@MockitoBean
	private NotificacionService notificacionService;

	// ── updateCliente: campos restantes ────────────────────────────────────────

	@Test
	void updateCliente_password_persistaHash() {
		Cliente cliente = persistCliente();
		UpdateClienteRequest request = new UpdateClienteRequest("NuevaPass1!", null, null, null, null, null);

		configUsuarioService.updateCliente(cliente.getEmail(), request, null);

		String hash = clienteRepository.findById(cliente.getId()).orElseThrow().getPasswordHash();
		assertThat(hash).isNotEqualTo(DUMMY_HASH).startsWith("$2a");
		assertThat(passwordEncoder.matches("NuevaPass1!", hash)).isTrue();
	}

	@Test
	void updateCliente_apellido_persistaCambio() {
		Cliente cliente = persistCliente();
		UpdateClienteRequest request = new UpdateClienteRequest(null, null, "Lopez", null, null, null);

		configUsuarioService.updateCliente(cliente.getEmail(), request, null);

		assertThat(clienteRepository.findById(cliente.getId()).orElseThrow().getApellido()).isEqualTo("Lopez");
	}

	@Test
	void updateCliente_fechaNacimiento_persistaCambio() {
		Cliente cliente = persistCliente();
		UpdateClienteRequest request = new UpdateClienteRequest(null, null, null, null, null, LocalDate.of(2000, 1, 1));

		configUsuarioService.updateCliente(cliente.getEmail(), request, null);

		assertThat(clienteRepository.findById(cliente.getId()).orElseThrow().getFechaNacimiento())
				.isEqualTo(LocalDate.of(2000, 1, 1));
	}

	@Test
	void updateCliente_ciCambiadaNoDuplicada_persistaCambio() {
		Cliente cliente = persistClienteConCi(11111111L);
		UpdateClienteRequest request = new UpdateClienteRequest(null, null, null, 22222222L, null, null);

		configUsuarioService.updateCliente(cliente.getEmail(), request, null);

		assertThat(clienteRepository.findById(cliente.getId()).orElseThrow().getCi()).isEqualTo(22222222L);
	}

	@Test
	void updateCliente_conImagen_seteaFotoPathYBorraAnterior() {
		Cliente cliente = persistCliente();
		cliente.setFotoPath("usuarios/cliente/viejo/profile.jpg");
		clienteRepository.save(cliente);
		UpdateClienteRequest request = new UpdateClienteRequest("Nombre", null, null, null, null, null);

		configUsuarioService.updateCliente(cliente.getEmail(), request, imagen());

		String fotoPath = clienteRepository.findById(cliente.getId()).orElseThrow().getFotoPath();
		assertThat(fotoPath).isNotEqualTo("usuarios/cliente/viejo/profile.jpg").endsWith("profile.jpg");
	}

	// ── recoverPass ────────────────────────────────────────────────────────────

	@Test
	void recoverPass_delegaEnvioANotificacion() throws Exception {
		doNothing().when(notificacionService).enviarMailRecuperacion(anyString());

		configUsuarioService.recoverPass("cliente@sabore.com");

		verify(notificacionService).enviarMailRecuperacion("cliente@sabore.com");
	}

	// ── updatePass ─────────────────────────────────────────────────────────────

	@Test
	void updatePass_codigoInexistente_lanzaCodigoInvalido() {
		assertThatThrownBy(() -> configUsuarioService.updatePass(
						new RecuperarContrasenaDTO("cliente@sabore.com", "000000", "NuevaPass1!")))
				.isInstanceOf(CodigoInvalidoException.class);
	}

	@Test
	void updatePass_emailNoCoincide_lanzaAccessDenied() {
		Cliente cliente = persistCliente();
		CodigoVerificacion codigo = persistCodigoPara(cliente);

		assertThatThrownBy(() -> configUsuarioService.updatePass(
						new RecuperarContrasenaDTO("otro@sabore.com", codigo.getCodigo(), "NuevaPass1!")))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void updatePass_codigoExpirado_lanzaCodigoExpirado() {
		Cliente cliente = persistCliente();
		CodigoVerificacion codigo = new CodigoVerificacion();
		codigo.setUsuario(cliente);
		ReflectionTestUtils.setField(codigo, "expiracion", Instant.now().minus(Duration.ofMinutes(1)));
		codigoActivacionRepository.save(codigo);

		assertThatThrownBy(() -> configUsuarioService.updatePass(
						new RecuperarContrasenaDTO(cliente.getEmail(), codigo.getCodigo(), "NuevaPass1!")))
				.isInstanceOf(CodigoExpiradoException.class);
	}

	@Test
	void updatePass_exitoso_borraCodigoYActualizaHash() {
		Cliente cliente = persistCliente();
		CodigoVerificacion codigo = persistCodigoPara(cliente);
		String token = codigo.getCodigo();

		configUsuarioService.updatePass(new RecuperarContrasenaDTO(cliente.getEmail(), token, "NuevaPass1!"));

		assertThat(codigoActivacionRepository.findById(token)).isEmpty();
		String hash = clienteRepository.findById(cliente.getId()).orElseThrow().getPasswordHash();
		assertThat(hash).isNotEqualTo(DUMMY_HASH);
		assertThat(passwordEncoder.matches("NuevaPass1!", hash)).isTrue();
	}

	// ── helpers ────────────────────────────────────────────────────────────────

	private static MultipartFile imagen() {
		return new MockMultipartFile("imagen", "foto.jpg", "image/jpeg", new byte[] { 1, 2, 3 });
	}

	private CodigoVerificacion persistCodigoPara(Cliente cliente) {
		CodigoVerificacion codigo = new CodigoVerificacion();
		codigo.setUsuario(cliente);
		return codigoActivacionRepository.save(codigo);
	}

	private Cliente persistCliente() {
		long ci = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 90000000L + 10000000L;
		return persistClienteConCi(ci);
	}

	private Cliente persistClienteConCi(long ci) {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "cliente-cus-" + suffix + "@test.com";
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 1234, 501);
		Cliente cliente = new Cliente(
				email, DUMMY_HASH, "Nombre", "Apellido", ci, direccion, LocalDate.of(1990, 5, 15), true);
		return clienteRepository.save(cliente);
	}
}
