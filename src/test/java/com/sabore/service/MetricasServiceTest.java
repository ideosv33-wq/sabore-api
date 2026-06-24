/*
 * Tests unitarios de MetricasService: parseo de mes, autorización del local y mapeo de agregados.
 */
package com.sabore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.MetodoPago;
import com.sabore.enums.Rol;
import com.sabore.exception.MesInvalidoException;
import com.sabore.postventa.MapaPedidosPuntoResponse;
import com.sabore.postventa.MetricasRepository;
import com.sabore.postventa.MetricasService;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.UsuarioRepository;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.local.Local;

@ExtendWith(MockitoExtension.class)
class MetricasServiceTest {

	private static final String EMAIL_LOCAL = "local@test.com";
	private static final long LOCAL_ID = 10L;

	@Mock
	private MetricasRepository metricasRepository;

	@Mock
	private UsuarioRepository usuarioRepository;

	@InjectMocks
	private MetricasService metricasService;

	private Local local;

	@BeforeEach
	void setUp() {
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "Rivera", 200, 2);
		local = new Local(
				EMAIL_LOCAL,
				"$2a$10$dummy",
				"LocalTest",
				direccion,
				"Razon Social",
				"123456789012",
				"BROU",
				"12345678",
				Set.of(MetodoPago.EFECTIVO),
				5,
				10f);
		local.setEstaHabilitado(EstadoLocal.HABILITADO);
		local.setEstaDisponible(DisponibilidadLocal.DISPONIBLE);
		ReflectionTestUtils.setField(local, "id", LOCAL_ID);
	}

	@Test
	void getMapaPedidos_mesValido_invocaRepoConRangoYMapeaRespuesta() {
		when(usuarioRepository.findByEmail(EMAIL_LOCAL)).thenReturn(Optional.of(local));
		LocalDateTime inicio = LocalDateTime.of(2026, 6, 1, 0, 0, 0);
		LocalDateTime fin = LocalDateTime.of(2026, 7, 1, 0, 0, 0);
		List<Object[]> filas = new ArrayList<>();
		filas.add(new Object[] {-34.891, -56.162, 45L});
		when(metricasRepository.findMapaPedidos(LOCAL_ID, inicio, fin)).thenReturn(filas);

		List<MapaPedidosPuntoResponse> result = metricasService.getMapaPedidos(EMAIL_LOCAL, "2026-06");

		assertThat(result).hasSize(1);
		assertThat(result.get(0).latitud()).isEqualTo(-34.891);
		assertThat(result.get(0).longitud()).isEqualTo(-56.162);
		assertThat(result.get(0).cantidad()).isEqualTo(45L);
		verify(metricasRepository).findMapaPedidos(eq(LOCAL_ID), eq(inicio), eq(fin));
	}

	@Test
	void getMapaPedidos_mesInvalido_lanzaMesInvalidoException() {
		when(usuarioRepository.findByEmail(EMAIL_LOCAL)).thenReturn(Optional.of(local));

		assertThatThrownBy(() -> metricasService.getMapaPedidos(EMAIL_LOCAL, "jun-2026"))
				.isInstanceOf(MesInvalidoException.class)
				.hasMessageContaining("yyyy-MM");
	}

	@Test
	void getMapaPedidos_emailCliente_lanzaAccessDenied() {
		Cliente cliente = mock(Cliente.class);
		when(cliente.getRol()).thenReturn(Rol.CLIENTE);
		when(usuarioRepository.findByEmail("cliente@test.com")).thenReturn(Optional.of(cliente));

		assertThatThrownBy(() -> metricasService.getMapaPedidos("cliente@test.com", "2026-06"))
				.isInstanceOf(AccessDeniedException.class);
	}
}
