/*
 * Tests unitarios de PlatoService: detalle e imagen de plato para cliente autenticado.
 */
package com.sabore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.MetodoPago;
import com.sabore.exception.PlatoNotFoundException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.plato.AlmacenamientoImagenPlatoService;
import com.sabore.plato.Plato;
import com.sabore.plato.PlatoRepository;
import com.sabore.plato.PlatoResponse;
import com.sabore.plato.PlatoService;
import com.sabore.categoria.CategoriaRepository;
import com.sabore.promocion.PromocionRepository;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.UsuarioRepository;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class PlatoServiceTest {

	private static final String EMAIL_CLIENTE = "cliente@test.com";
	private static final String EMAIL_LOCAL = "local@test.com";
	private static final long PLATO_ID = 5L;

	@Mock
	private PlatoRepository platoRepository;
	@Mock
	private LocalRepository localRepository;
	@Mock
	private UsuarioRepository usuarioRepository;
	@Mock
	private CategoriaRepository categoriaRepository;
	@Mock
	private PromocionRepository promocionRepository;
	@Mock
	private AlmacenamientoImagenPlatoService almacenamientoImagenPlatoService;

	@InjectMocks
	private PlatoService platoService;

	private Cliente cliente;
	private Local localHabilitado;
	private Plato platoDisponible;

	@BeforeEach
	void setUp() {
		cliente = buildCliente(EMAIL_CLIENTE);
		localHabilitado = buildLocal(EMAIL_LOCAL, EstadoLocal.HABILITADO);
		platoDisponible = new Plato(localHabilitado, "Pizza", "Muzzarella", 350f);
		platoDisponible.setEstaDisponible(true);
	}

	@Test
	void getPlatoByIdForCliente_platoVisible_devuelveDetalleConImagenUrlCliente() {
		when(usuarioRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(Optional.of(cliente));
		when(platoRepository.findByIdDisponibleWithLocal(PLATO_ID)).thenReturn(Optional.of(platoDisponible));

		PlatoResponse response = platoService.getPlatoByIdForCliente(EMAIL_CLIENTE, PLATO_ID);

		assertThat(response.nombre()).isEqualTo("Pizza");
		assertThat(response.imagenUrl()).isEqualTo("/cliente/platos/" + PLATO_ID + "/imagen");
	}

	@Test
	void getPlatoByIdForCliente_platoNoDisponible_lanzaNotFound() {
		when(usuarioRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(Optional.of(cliente));
		when(platoRepository.findByIdDisponibleWithLocal(PLATO_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> platoService.getPlatoByIdForCliente(EMAIL_CLIENTE, PLATO_ID))
				.isInstanceOf(PlatoNotFoundException.class);
	}

	@Test
	void getPlatoByIdForCliente_localNoDisponible_lanzaNotFound() {
		Local localNoDisponible = buildLocal("cerrado@test.com", EstadoLocal.HABILITADO);
		localNoDisponible.setEstaDisponible(DisponibilidadLocal.NO_DISPONIBLE);
		Plato plato = new Plato(localNoDisponible, "Pasta", "Fetuccini", 280f);
		plato.setEstaDisponible(true);

		when(usuarioRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(Optional.of(cliente));
		when(platoRepository.findByIdDisponibleWithLocal(PLATO_ID)).thenReturn(Optional.of(plato));

		assertThatThrownBy(() -> platoService.getPlatoByIdForCliente(EMAIL_CLIENTE, PLATO_ID))
				.isInstanceOf(PlatoNotFoundException.class);
	}

	@Test
	void getPlatoByIdForCliente_localBloqueado_lanzaNotFound() {
		Local localBloqueado = buildLocal("otro@test.com", EstadoLocal.BLOQUEADO);
		Plato plato = new Plato(localBloqueado, "Pasta", "Fetuccini", 280f);
		plato.setEstaDisponible(true);

		when(usuarioRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(Optional.of(cliente));
		when(platoRepository.findByIdDisponibleWithLocal(PLATO_ID)).thenReturn(Optional.of(plato));

		assertThatThrownBy(() -> platoService.getPlatoByIdForCliente(EMAIL_CLIENTE, PLATO_ID))
				.isInstanceOf(PlatoNotFoundException.class);
	}

	@Test
	void getPlatoByIdForCliente_jwtDeLocal_lanzaAccessDenied() {
		Local local = buildLocal(EMAIL_LOCAL, EstadoLocal.HABILITADO);
		when(usuarioRepository.findByEmail(EMAIL_LOCAL)).thenReturn(Optional.of(local));

		assertThatThrownBy(() -> platoService.getPlatoByIdForCliente(EMAIL_LOCAL, PLATO_ID))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void getPlatoByIdForCliente_clienteInexistente_lanzaUsuarioNotFound() {
		when(usuarioRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> platoService.getPlatoByIdForCliente(EMAIL_CLIENTE, PLATO_ID))
				.isInstanceOf(UsuarioNotFoundException.class);
	}

	@Test
	void getPlatoImagenPathForCliente_conRuta_devuelvePathHolder() {
		platoDisponible.setRutaImagen("locales/1/platos/5.jpg");
		Path path = Path.of("target/test-uploads/locales/1/platos/5.jpg");

		when(usuarioRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(Optional.of(cliente));
		when(platoRepository.findByIdDisponibleWithLocal(PLATO_ID)).thenReturn(Optional.of(platoDisponible));
		when(almacenamientoImagenPlatoService.readImagenPlato("locales/1/platos/5.jpg")).thenReturn(path);

		PlatoService.PathHolder holder = platoService.getPlatoImagenPathForCliente(EMAIL_CLIENTE, PLATO_ID);

		assertThat(holder.path()).isEqualTo(path);
		assertThat(holder.rutaRelativa()).isEqualTo("locales/1/platos/5.jpg");
	}

	@Test
	void getPlatoImagenPathForCliente_sinImagen_lanzaNotFound() {
		when(usuarioRepository.findByEmail(EMAIL_CLIENTE)).thenReturn(Optional.of(cliente));
		when(platoRepository.findByIdDisponibleWithLocal(PLATO_ID)).thenReturn(Optional.of(platoDisponible));

		assertThatThrownBy(() -> platoService.getPlatoImagenPathForCliente(EMAIL_CLIENTE, PLATO_ID))
				.isInstanceOf(PlatoNotFoundException.class);
	}

	private static Cliente buildCliente(String email) {
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		return new Cliente(
				email,
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"Ana",
				"García",
				12_345_678L,
				direccion,
				java.time.LocalDate.of(1990, 1, 1),
				true);
	}

	private static Local buildLocal(String email, EstadoLocal habilitado) {
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "Rivera", 200, 2);
		Local local = new Local(
				email,
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"LocalTest",
				direccion,
				"Razon Social",
				"211234567001",
				"BROU",
				"12345678",
				Set.of(MetodoPago.EFECTIVO),
				5,
				10f);
		local.setEstaHabilitado(habilitado);
		local.setEstaDisponible(DisponibilidadLocal.DISPONIBLE);
		return local;
	}
}
