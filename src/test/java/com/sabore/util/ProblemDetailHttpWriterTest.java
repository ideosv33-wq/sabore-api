/*
 * Tests unitarios de ProblemDetailHttpWriter: status, content-type problem+json y serialización.
 */
package com.sabore.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletResponse;

import com.fasterxml.jackson.databind.ObjectMapper;

class ProblemDetailHttpWriterTest {

	private final ObjectMapper objectMapper = new ObjectMapper();

	private ProblemDetailHttpWriter writer;

	@BeforeEach
	void setUp() {
		writer = new ProblemDetailHttpWriter(objectMapper);
	}

	@Test
	void write_seteaStatusYContentTypeProblemJson() throws Exception {
		MockHttpServletResponse response = new MockHttpServletResponse();
		ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "recurso inexistente");
		detail.setTitle("No encontrado");

		writer.write(response, detail);

		assertThat(response.getStatus()).isEqualTo(404);
		assertThat(response.getContentType()).startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		assertThat(response.getCharacterEncoding()).isEqualTo("UTF-8");
	}

	@Test
	void write_serializaTitleStatusYDetailEnElCuerpo() throws Exception {
		MockHttpServletResponse response = new MockHttpServletResponse();
		ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "email inválido");
		detail.setTitle("Validación");

		writer.write(response, detail);

		String body = response.getContentAsString();
		assertThat(body).contains("\"status\":400");
		assertThat(body).contains("\"title\":\"Validación\"");
		assertThat(body).contains("\"detail\":\"email inválido\"");
	}

	@Test
	void write_paraError500_incluyeStatusCorrecto() throws Exception {
		MockHttpServletResponse response = new MockHttpServletResponse();
		ProblemDetail detail = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
		detail.setTitle("Error inesperado");

		writer.write(response, detail);

		assertThat(response.getStatus()).isEqualTo(500);
		assertThat(response.getContentAsString()).contains("\"status\":500");
	}
}
