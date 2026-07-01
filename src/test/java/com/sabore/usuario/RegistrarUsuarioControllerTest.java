/*
 * Tests de integración (MockMvc standalone) de RegistrarUsuarioController.createCliente:
 * binding multipart del DTO anidado (dirección, fecha dd/MM/yyyy), @Valid, status y delegación.
 */
package com.sabore.usuario;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;

import com.sabore.exception.GlobalExceptionHandler;
import com.sabore.usuario.cliente.NewClienteDTO;

@ExtendWith(MockitoExtension.class)
class RegistrarUsuarioControllerTest {

	@Mock
	private RegistrarUsuarioService registrarUsuarioService;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new RegistrarUsuarioController(registrarUsuarioService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@Test
	void createCliente_datosValidos_devuelve200YDelega() throws Exception {
		when(registrarUsuarioService.createCliente(any(NewClienteDTO.class), any()))
				.thenReturn(new RegistroResponse("Cliente registrado. Revise su email."));

		mockMvc.perform(multipart("/registrar-cliente")
						.file(jsonPart(validJson("maria@example.com", "Sabor123!")))
						.file(imagenPart()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.mensaje").value("Cliente registrado. Revise su email."));

		ArgumentCaptor<NewClienteDTO> cap = ArgumentCaptor.forClass(NewClienteDTO.class);
		verify(registrarUsuarioService).createCliente(cap.capture(), any(MultipartFile.class));
		org.assertj.core.api.Assertions.assertThat(cap.getValue().email()).isEqualTo("maria@example.com");
		org.assertj.core.api.Assertions.assertThat(cap.getValue().ci()).isEqualTo(12345678L);
		org.assertj.core.api.Assertions.assertThat(cap.getValue().direccion().calle()).isEqualTo("Av Italia");
	}

	@Test
	void createCliente_emailInvalido_devuelve400() throws Exception {
		mockMvc.perform(multipart("/registrar-cliente")
						.file(jsonPart(validJson("no-es-un-email", "Sabor123!"))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Validación fallida"))
				.andExpect(jsonPath("$.errors.email").exists());
	}

	@Test
	void createCliente_passwordInvalida_devuelve400() throws Exception {
		mockMvc.perform(multipart("/registrar-cliente")
						.file(jsonPart(validJson("ana@example.com", "123"))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Validación fallida"))
				.andExpect(jsonPath("$.errors.password").exists());
	}

	// ── helpers ────────────────────────────────────────────────────────────────

	private static String validJson(String email, String password) {
		return "{\"email\":\"" + email + "\","
				+ "\"password\":\"" + password + "\","
				+ "\"nombre\":\"Maria\",\"apellido\":\"Garcia\",\"ci\":12345678,"
				+ "\"direccion\":{\"departamento\":\"MONTEVIDEO\",\"localidad\":\"Centro\","
				+ "\"calle\":\"Av Italia\",\"numero\":1234},"
				+ "\"fechaNacimiento\":\"01/01/1990\"}";
	}

	private static MockMultipartFile jsonPart(String json) {
		return new MockMultipartFile("datos", "datos", MediaType.APPLICATION_JSON_VALUE, json.getBytes());
	}

	private static MockMultipartFile imagenPart() {
		return new MockMultipartFile("imagen", "foto.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[] { 1, 2 });
	}
}
