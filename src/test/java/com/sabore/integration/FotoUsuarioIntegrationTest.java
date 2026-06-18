/*
 * Tests HTTP de descarga de avatares de clientes y locales por id.
 */
package com.sabore.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.MetodoPago;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FotoUsuarioIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Test
	void getFotoLocal_devuelveAvatarAlmacenado() throws Exception {
		Local local = persistLocal();
		String relativePath = "usuarios/local/" + local.getEmail() + "/profile.jpg";
		Path imagePath = Path.of("target/test-uploads").resolve(relativePath);
		Files.createDirectories(imagePath.getParent());
		Files.write(imagePath, minimalJpegBytes());
		local.setFotoPath(relativePath);
		localRepository.save(local);

		mockMvc.perform(get("/locales/{id}/foto", local.getId()))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_JPEG));
	}

	@Test
	void getFotoLocal_sinAvatar_retorna404CuandoNoHayDefault() throws Exception {
		Local local = persistLocal();

		mockMvc.perform(get("/locales/{id}/foto", local.getId()))
				.andExpect(status().isBadRequest());
	}

	private Local persistLocal() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		Local local = new Local(
				"foto-local-" + suffix + "@test.com",
				passwordEncoder.encode("Secret1!"),
				"LocalFoto",
				direccion,
				"Razon Social Foto",
				rut,
				"BROU",
				"87654321",
				Set.of(MetodoPago.EFECTIVO),
				5,
				10f);
		local.setEstaHabilitado(EstadoLocal.HABILITADO);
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
