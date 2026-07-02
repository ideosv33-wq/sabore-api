/*
 * Unitario de CalificacionService: ejercita el alta (sin duplicados, cliente y local
 * habilitados, con pedido entregado), la modificación y baja con su control de
 * pertenencia, y los listados/consulta con armado de URL de foto. Mockea los
 * repositorios e inyecta baseUrl por reflexión: sin Spring, sin BD.
 */
package com.sabore.calificacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.sabore.enums.EstadoLocal;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.EstadoUsuario;
import com.sabore.enums.TipoCalificacion;
import com.sabore.exception.CalificacionNoPerteneceACliente;
import com.sabore.exception.CalificacionNotFoundException;
import com.sabore.exception.ClienteYaCalificoEseLocal;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.LocalNotFoundException;
import com.sabore.exception.PedidoEntregadoNotFoundException;
import com.sabore.exception.UsuarioBloqueadoException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.pedido.PedidoRepository;
import com.sabore.support.CalificacionBuilder;
import com.sabore.support.ClienteBuilder;
import com.sabore.support.LocalBuilder;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CalificacionServiceTest {

	@Mock private CalificacionRepository calificacionRepository;
	@Mock private LocalRepository localRepository;
	@Mock private ClienteRepository clienteRepository;
	@Mock private PedidoRepository pedidoRepository;

	@InjectMocks private CalificacionService calificacionService;

	private static final String BASE_URL = "http://localhost:8080";
	private static final String CLIENTE_EMAIL = "cliente@test.com";
	private static final String LOCAL_EMAIL = "local@test.com";
	private static final long CLIENTE_ID = 1L;
	private static final long LOCAL_ID = 10L;
	private static final int CALIFICACION_ID = 50;

	private Cliente cliente;
	private Local local;

	@BeforeEach
	void setUp() {
		ReflectionTestUtils.setField(calificacionService, "baseUrl", BASE_URL);
		cliente = ClienteBuilder.unCliente().withId(CLIENTE_ID).email(CLIENTE_EMAIL).nombre("Juan").build();
		local = LocalBuilder.unLocal().withId(LOCAL_ID).nombre("LocalTest").build();
	}

	// ── calificarLocal ─────────────────────────────────────────────────────

	@Test
	void calificarLocal_clienteActivoLocalHabilitadoConPedidoEntregado_guarda() {
		NewCalificacionDTO dto = new NewCalificacionDTO(5, "todo perfecto");
		when(calificacionRepository.existeCalificacionClienteALocal(CLIENTE_EMAIL, LOCAL_ID, TipoCalificacion.CLIENTE_A_LOCAL)).thenReturn(false);
		when(localRepository.findById(LOCAL_ID)).thenReturn(Optional.of(local));
		when(clienteRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.of(cliente));
		when(pedidoRepository.clienteTienePedidoEntregadoLocal(CLIENTE_ID, LOCAL_ID, EstadoPedido.ENTREGADO))
				.thenReturn(true);

		CalificacionResponse response = calificacionService.calificarLocal(dto, CLIENTE_EMAIL, LOCAL_ID);

		assertThat(response.mensaje()).isEqualTo("Calificacion creada con exito");
		verify(calificacionRepository).save(any(Calificacion.class));
	}

	@Test
	void calificarLocal_yaCalificoEseLocal_lanzaClienteYaCalifico() {
		when(calificacionRepository.existeCalificacionClienteALocal(CLIENTE_EMAIL, LOCAL_ID, TipoCalificacion.CLIENTE_A_LOCAL)).thenReturn(true);

		assertThatThrownBy(() -> calificacionService.calificarLocal(
				new NewCalificacionDTO(5, "x"), CLIENTE_EMAIL, LOCAL_ID))
				.isInstanceOf(ClienteYaCalificoEseLocal.class);
		verify(calificacionRepository, never()).save(any());
	}

	@Test
	void calificarLocal_localNoExiste_lanzaLocalNotFound() {
		when(calificacionRepository.existeCalificacionClienteALocal(CLIENTE_EMAIL, LOCAL_ID, TipoCalificacion.CLIENTE_A_LOCAL)).thenReturn(false);
		when(localRepository.findById(LOCAL_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> calificacionService.calificarLocal(
				new NewCalificacionDTO(5, "x"), CLIENTE_EMAIL, LOCAL_ID))
				.isInstanceOf(LocalNotFoundException.class);
	}

	@Test
	void calificarLocal_clienteNoExiste_lanzaUsuarioNotFound() {
		when(calificacionRepository.existeCalificacionClienteALocal(CLIENTE_EMAIL, LOCAL_ID, TipoCalificacion.CLIENTE_A_LOCAL)).thenReturn(false);
		when(localRepository.findById(LOCAL_ID)).thenReturn(Optional.of(local));
		when(clienteRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> calificacionService.calificarLocal(
				new NewCalificacionDTO(5, "x"), CLIENTE_EMAIL, LOCAL_ID))
				.isInstanceOf(UsuarioNotFoundException.class);
	}

	@Test
	void calificarLocal_clienteBloqueado_lanzaUsuarioBloqueado() {
		cliente.setEstado(EstadoUsuario.BLOQUEADO);
		when(calificacionRepository.existeCalificacionClienteALocal(CLIENTE_EMAIL, LOCAL_ID, TipoCalificacion.CLIENTE_A_LOCAL)).thenReturn(false);
		when(localRepository.findById(LOCAL_ID)).thenReturn(Optional.of(local));
		when(clienteRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.of(cliente));

		assertThatThrownBy(() -> calificacionService.calificarLocal(
				new NewCalificacionDTO(5, "x"), CLIENTE_EMAIL, LOCAL_ID))
				.isInstanceOf(UsuarioBloqueadoException.class);
		verify(calificacionRepository, never()).save(any());
	}

	@Test
	void calificarLocal_localBloqueado_lanzaLocalNoHabilitado() {
		Local bloqueado = LocalBuilder.unLocal().withId(LOCAL_ID).estaHabilitado(EstadoLocal.BLOQUEADO).build();
		when(calificacionRepository.existeCalificacionClienteALocal(CLIENTE_EMAIL, LOCAL_ID, TipoCalificacion.CLIENTE_A_LOCAL)).thenReturn(false);
		when(localRepository.findById(LOCAL_ID)).thenReturn(Optional.of(bloqueado));
		when(clienteRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.of(cliente));

		assertThatThrownBy(() -> calificacionService.calificarLocal(
				new NewCalificacionDTO(5, "x"), CLIENTE_EMAIL, LOCAL_ID))
				.isInstanceOf(LocalNoHabilitadoException.class);
	}

	@Test
	void calificarLocal_sinPedidoEntregado_lanzaPedidoEntregadoNotFound() {
		when(calificacionRepository.existeCalificacionClienteALocal(CLIENTE_EMAIL, LOCAL_ID, TipoCalificacion.CLIENTE_A_LOCAL)).thenReturn(false);
		when(localRepository.findById(LOCAL_ID)).thenReturn(Optional.of(local));
		when(clienteRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.of(cliente));
		when(pedidoRepository.clienteTienePedidoEntregadoLocal(CLIENTE_ID, LOCAL_ID, EstadoPedido.ENTREGADO))
				.thenReturn(false);

		assertThatThrownBy(() -> calificacionService.calificarLocal(
				new NewCalificacionDTO(5, "x"), CLIENTE_EMAIL, LOCAL_ID))
				.isInstanceOf(PedidoEntregadoNotFoundException.class);
		verify(calificacionRepository, never()).save(any());
	}

	// ── modificarCalificacionLocal ─────────────────────────────────────────

	@Test
	void modificarCalificacionLocal_propiaYHabilitada_actualizaYGuarda() {
		Calificacion calificacion = CalificacionBuilder.unaCalificacion(local, cliente)
				.withId(CALIFICACION_ID).valor(5).descripcion("vieja").build();
		when(calificacionRepository.findById(CALIFICACION_ID)).thenReturn(Optional.of(calificacion));
		when(clienteRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.of(cliente));

		CalificacionResponse response = calificacionService.modificarCalificacion(
				new UpdateCalificacionDTO(3, "estuvo bien"), CLIENTE_EMAIL, CALIFICACION_ID);

		assertThat(response.mensaje()).isEqualTo("Calificacion modificada con exito");
		assertThat(calificacion.getValor()).isEqualTo(3);
		assertThat(calificacion.getDescripcion()).isEqualTo("estuvo bien");
		verify(calificacionRepository).save(calificacion);
	}

	@Test
	void modificarCalificacionLocal_noExiste_lanzaCalificacionNotFound() {
		when(calificacionRepository.findById(CALIFICACION_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> calificacionService.modificarCalificacion(
				new UpdateCalificacionDTO(3, "x"), CLIENTE_EMAIL, CALIFICACION_ID))
				.isInstanceOf(CalificacionNotFoundException.class);
	}

	@Test
	void modificarCalificacionLocal_deOtroCliente_lanzaNoPerteneceACliente() {
		Cliente otroCliente = ClienteBuilder.unCliente().withId(2L).email("otro@test.com").build();
		Calificacion calificacion = CalificacionBuilder.unaCalificacion(local, otroCliente)
				.withId(CALIFICACION_ID).build();
		when(calificacionRepository.findById(CALIFICACION_ID)).thenReturn(Optional.of(calificacion));

		assertThatThrownBy(() -> calificacionService.modificarCalificacion(
				new UpdateCalificacionDTO(3, "x"), CLIENTE_EMAIL, CALIFICACION_ID))
				.isInstanceOf(CalificacionNoPerteneceACliente.class);
		verify(calificacionRepository, never()).save(any());
	}

	@Test
	void modificarCalificacionLocal_localBloqueado_lanzaLocalNoHabilitado() {
		Local bloqueado = LocalBuilder.unLocal().withId(LOCAL_ID).estaHabilitado(EstadoLocal.BLOQUEADO).build();
		Calificacion calificacion = CalificacionBuilder.unaCalificacion(bloqueado, cliente)
				.withId(CALIFICACION_ID).build();
		when(calificacionRepository.findById(CALIFICACION_ID)).thenReturn(Optional.of(calificacion));

		assertThatThrownBy(() -> calificacionService.modificarCalificacion(
				new UpdateCalificacionDTO(3, "x"), CLIENTE_EMAIL, CALIFICACION_ID))
				.isInstanceOf(LocalNoHabilitadoException.class);
	}

	@Test
	void modificarCalificacionLocal_clienteBloqueado_lanzaUsuarioBloqueado() {
		cliente.setEstado(EstadoUsuario.BLOQUEADO);
		Calificacion calificacion = CalificacionBuilder.unaCalificacion(local, cliente)
				.withId(CALIFICACION_ID).build();
		when(calificacionRepository.findById(CALIFICACION_ID)).thenReturn(Optional.of(calificacion));

		assertThatThrownBy(() -> calificacionService.modificarCalificacion(
				new UpdateCalificacionDTO(3, "x"), CLIENTE_EMAIL, CALIFICACION_ID))
				.isInstanceOf(UsuarioBloqueadoException.class);
	}

	// ── eliminarCalificacionLocal ──────────────────────────────────────────

	@Test
	void eliminarCalificacionLocal_propiaYHabilitada_borra() {
		Calificacion calificacion = CalificacionBuilder.unaCalificacion(local, cliente)
				.withId(CALIFICACION_ID).build();
		when(calificacionRepository.findById(CALIFICACION_ID)).thenReturn(Optional.of(calificacion));
		when(clienteRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.of(cliente));

		calificacionService.eliminarCalificacion(CLIENTE_EMAIL, CALIFICACION_ID);

		verify(calificacionRepository).delete(calificacion);
	}

	@Test
	void eliminarCalificacionLocal_noExiste_lanzaCalificacionNotFound() {
		when(calificacionRepository.findById(CALIFICACION_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> calificacionService.eliminarCalificacion(CLIENTE_EMAIL, CALIFICACION_ID))
				.isInstanceOf(CalificacionNotFoundException.class);
		verify(calificacionRepository, never()).delete(any());
	}

	// ── listarCalificacionesDeLocal ────────────────────────────────────────

	@Test
	void listarCalificacionesDeLocal_localExiste_mapeaDTOConUrlFoto() {
		Calificacion calificacion = CalificacionBuilder.unaCalificacion(local, cliente)
				.withId(CALIFICACION_ID).valor(4).descripcion("rico").build();
		when(localRepository.existsById(LOCAL_ID)).thenReturn(true);
		when(calificacionRepository.findByLocalIdAndTipo(eq(LOCAL_ID), eq(TipoCalificacion.CLIENTE_A_LOCAL), any()))
				.thenReturn(List.of(calificacion));

		List<CalificacionLocalDTO> result = calificacionService.listarCalificacionesALocal(LOCAL_ID, null, 0, 20);

		assertThat(result).hasSize(1);
		CalificacionLocalDTO dto = result.get(0);
		assertThat(dto.id()).isEqualTo(CALIFICACION_ID);
		assertThat(dto.puntaje()).isEqualTo(4);
		assertThat(dto.comentario()).isEqualTo("rico");
		assertThat(dto.idCliente()).isEqualTo(CLIENTE_ID);
		assertThat(dto.nombreCliente()).isEqualTo("Juan");
		assertThat(dto.idLocal()).isEqualTo(LOCAL_ID);
		assertThat(dto.nombreLocal()).isEqualTo("LocalTest");
		assertThat(dto.urlFotoCalifica()).isEqualTo(BASE_URL + "/clientes/" + CLIENTE_ID + "/foto");
	}

	@Test
	void listarCalificacionesDeLocal_localNoExiste_lanzaLocalNotFound() {
		when(localRepository.existsById(LOCAL_ID)).thenReturn(false);

		assertThatThrownBy(() -> calificacionService.listarCalificacionesALocal(LOCAL_ID, null, 0, 20))
				.isInstanceOf(LocalNotFoundException.class);
	}

	// ── obtenerCalificacion ────────────────────────────────────────────────

	@Test
	void obtenerCalificacion_existente_devuelveDTO() {
		Calificacion calificacion = CalificacionBuilder.unaCalificacion(local, cliente)
				.withId(CALIFICACION_ID).valor(5).descripcion("excelente").build();
		when(calificacionRepository.findById(CALIFICACION_ID)).thenReturn(Optional.of(calificacion));

		CalificacionLocalDTO dto = calificacionService.obtenerCalificacion(CALIFICACION_ID);

		assertThat(dto.id()).isEqualTo(CALIFICACION_ID);
		assertThat(dto.puntaje()).isEqualTo(5);
		assertThat(dto.comentario()).isEqualTo("excelente");
		assertThat(dto.urlFotoCalifica()).isEqualTo(BASE_URL + "/clientes/" + CLIENTE_ID + "/foto");
	}

	@Test
	void obtenerCalificacion_noExiste_lanzaCalificacionNotFound() {
		when(calificacionRepository.findById(CALIFICACION_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> calificacionService.obtenerCalificacion(CALIFICACION_ID))
				.isInstanceOf(CalificacionNotFoundException.class);
	}

	// ── obtenerCalificacionGlobalLocal ─────────────────────────────────────

	@Test
	void obtenerCalificacionGlobalLocal_conCalificaciones_redondeaAUnDecimal() {
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(calificacionRepository.promedioCalificacionLocal(LOCAL_ID, TipoCalificacion.CLIENTE_A_LOCAL))
				.thenReturn(4.8333);
		when(calificacionRepository.countByLocalIdAndTipo(LOCAL_ID, TipoCalificacion.CLIENTE_A_LOCAL))
				.thenReturn(6L);

		CalificacionGlobalResponse response = calificacionService.obtenerCalificacionGlobalLocal(LOCAL_EMAIL);

		assertThat(response.calificacionGlobal()).isEqualTo(4.8);
		assertThat(response.cantidadCalificaciones()).isEqualTo(6L);
	}

	@Test
	void obtenerCalificacionGlobalLocal_sinCalificaciones_devuelveCero() {
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(calificacionRepository.promedioCalificacionLocal(LOCAL_ID, TipoCalificacion.CLIENTE_A_LOCAL))
				.thenReturn(null);
		when(calificacionRepository.countByLocalIdAndTipo(LOCAL_ID, TipoCalificacion.CLIENTE_A_LOCAL))
				.thenReturn(0L);

		CalificacionGlobalResponse response = calificacionService.obtenerCalificacionGlobalLocal(LOCAL_EMAIL);

		assertThat(response.calificacionGlobal()).isEqualTo(0.0);
		assertThat(response.cantidadCalificaciones()).isEqualTo(0L);
	}

	@Test
	void obtenerCalificacionGlobalLocal_localNoExiste_lanzaLocalNotFound() {
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> calificacionService.obtenerCalificacionGlobalLocal(LOCAL_EMAIL))
				.isInstanceOf(LocalNotFoundException.class);
	}

	// ── obtenerCalificacionGlobalCliente ───────────────────────────────────

	@Test
	void obtenerCalificacionGlobalCliente_conCalificaciones_redondeaAUnDecimal() {
		when(clienteRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.of(cliente));
		when(calificacionRepository.promedioCalificacionCliente(CLIENTE_ID, TipoCalificacion.LOCAL_A_CLIENTE))
				.thenReturn(3.45);
		when(calificacionRepository.countByClienteIdAndTipo(CLIENTE_ID, TipoCalificacion.LOCAL_A_CLIENTE))
				.thenReturn(4L);

		CalificacionGlobalResponse response = calificacionService.obtenerCalificacionGlobalCliente(CLIENTE_EMAIL);

		assertThat(response.calificacionGlobal()).isEqualTo(3.5);
		assertThat(response.cantidadCalificaciones()).isEqualTo(4L);
	}

	@Test
	void obtenerCalificacionGlobalCliente_sinCalificaciones_devuelveCero() {
		when(clienteRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.of(cliente));
		when(calificacionRepository.promedioCalificacionCliente(CLIENTE_ID, TipoCalificacion.LOCAL_A_CLIENTE))
				.thenReturn(null);
		when(calificacionRepository.countByClienteIdAndTipo(CLIENTE_ID, TipoCalificacion.LOCAL_A_CLIENTE))
				.thenReturn(0L);

		CalificacionGlobalResponse response = calificacionService.obtenerCalificacionGlobalCliente(CLIENTE_EMAIL);

		assertThat(response.calificacionGlobal()).isEqualTo(0.0);
		assertThat(response.cantidadCalificaciones()).isEqualTo(0L);
	}

	@Test
	void obtenerCalificacionGlobalCliente_clienteNoExiste_lanzaUsuarioNotFound() {
		when(clienteRepository.findByEmail(CLIENTE_EMAIL)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> calificacionService.obtenerCalificacionGlobalCliente(CLIENTE_EMAIL))
				.isInstanceOf(UsuarioNotFoundException.class);
	}

	@Test
	void calificacionGlobalParaLocal_conCalificaciones_redondeaAUnDecimal() {
		when(calificacionRepository.promedioCalificacionLocal(LOCAL_ID, TipoCalificacion.CLIENTE_A_LOCAL))
				.thenReturn(4.8333);
		when(calificacionRepository.countByLocalIdAndTipo(LOCAL_ID, TipoCalificacion.CLIENTE_A_LOCAL))
				.thenReturn(6L);

		CalificacionGlobalResponse response = calificacionService.calificacionGlobalParaLocal(LOCAL_ID);

		assertThat(response.calificacionGlobal()).isEqualTo(4.8);
		assertThat(response.cantidadCalificaciones()).isEqualTo(6L);
	}

	@Test
	void calificacionGlobalPorLocalIds_agrupaPorId() {
		Object[] row = new Object[] { LOCAL_ID, 5.0, 2L };
		List<Object[]> rows = new ArrayList<>();
		rows.add(row);
		when(calificacionRepository.promediosLocalesPorIds(Set.of(LOCAL_ID, 99L), TipoCalificacion.CLIENTE_A_LOCAL))
				.thenReturn(rows);

		Map<Long, CalificacionGlobalResponse> mapa =
				calificacionService.calificacionGlobalPorLocalIds(Set.of(LOCAL_ID, 99L));

		assertThat(mapa).containsKey(LOCAL_ID);
		assertThat(mapa.get(LOCAL_ID).calificacionGlobal()).isEqualTo(5.0);
		assertThat(mapa.get(LOCAL_ID).cantidadCalificaciones()).isEqualTo(2L);
		assertThat(mapa).doesNotContainKey(99L);
	}

	@Test
	void calificacionGlobalPorClienteIds_listaVacia_devuelveMapaVacio() {
		assertThat(calificacionService.calificacionGlobalPorClienteIds(List.of())).isEmpty();
	}
}
