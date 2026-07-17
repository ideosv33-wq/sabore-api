/*
 * Tests unitarios de FavoritoService: alta, baja y listado paginado de platos favoritos.
 * Aíslan repositorios con Mockito y verifican todas las reglas de elegibilidad del cliente y plato.
 */
package com.sabore.postventa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.sabore.enums.EstadoLocal;
import com.sabore.exception.FavoritoNoExisteException;
import com.sabore.exception.FavoritoYaExisteException;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.PlatoNoDisponibleException;
import com.sabore.exception.PlatoNotFoundException;
import com.sabore.exception.UsuarioNoVerificadoException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.plato.Plato;
import com.sabore.plato.PlatoRepository;
import com.sabore.plato.PlatoResponse;
import com.sabore.support.ClienteBuilder;
import com.sabore.support.LocalBuilder;
import com.sabore.support.PlatoBuilder;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;

@ExtendWith(MockitoExtension.class)
class FavoritoServiceTest {

	private static final String EMAIL = "cliente@test.com";
	private static final Long PLATO_ID = 100L;

	@Mock
	private FavoritoRepository favoritoRepository;
	@Mock
	private ClienteRepository clienteRepository;
	@Mock
	private PlatoRepository platoRepository;

	@InjectMocks
	private FavoritoService favoritoService;

	private Cliente cliente;
	private Local local;
	private Plato plato;

	@BeforeEach
	void setUp() {
		cliente = ClienteBuilder.unCliente().email(EMAIL).withId(1L).build();
		local = LocalBuilder.unLocal().withId(10L).build();
		plato = PlatoBuilder.unPlato(local).withId(PLATO_ID).build();
	}

	@Test
	void addFavorito_datosValidos_guardaYDevuelveIds() {
		when(clienteRepository.findByEmail(EMAIL)).thenReturn(Optional.of(cliente));
		when(platoRepository.findById(PLATO_ID)).thenReturn(Optional.of(plato));
		when(favoritoRepository.existsByClienteAndPlato(cliente, plato)).thenReturn(false);
		when(favoritoRepository.save(org.mockito.ArgumentMatchers.any(Favorito.class)))
				.thenAnswer(invocation -> {
					Favorito favorito = invocation.getArgument(0);
					ReflectionTestUtils.setField(favorito, "id", 50L);
					return favorito;
				});

		FavoritoService.FavoritoResponse response = favoritoService.addFavorito(EMAIL, PLATO_ID);

		assertThat(response.id()).isEqualTo(50L);
		assertThat(response.clienteId()).isEqualTo(cliente.getId());
		assertThat(response.platoId()).isEqualTo(plato.getId());
		verify(favoritoRepository).save(org.mockito.ArgumentMatchers.any(Favorito.class));
	}

	@Test
	void addFavorito_clienteInexistente_lanzaUsuarioNotFound() {
		when(clienteRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> favoritoService.addFavorito(EMAIL, PLATO_ID))
				.isInstanceOf(UsuarioNotFoundException.class);
		verify(platoRepository, never()).findById(PLATO_ID);
	}

	@Test
	void addFavorito_platoInexistente_lanzaPlatoNotFound() {
		when(clienteRepository.findByEmail(EMAIL)).thenReturn(Optional.of(cliente));
		when(platoRepository.findById(PLATO_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> favoritoService.addFavorito(EMAIL, PLATO_ID))
				.isInstanceOf(PlatoNotFoundException.class);
	}

	@Test
	void addFavorito_platoNoDisponible_lanzaPlatoNoDisponible() {
		plato.setEstaDisponible(false);
		stubClienteYPlato();

		assertThatThrownBy(() -> favoritoService.addFavorito(EMAIL, PLATO_ID))
				.isInstanceOf(PlatoNoDisponibleException.class);
	}

	@Test
	void addFavorito_localBloqueado_lanzaLocalNoHabilitado() {
		local.setEstaHabilitado(EstadoLocal.BLOQUEADO);
		stubClienteYPlato();

		assertThatThrownBy(() -> favoritoService.addFavorito(EMAIL, PLATO_ID))
				.isInstanceOf(LocalNoHabilitadoException.class);
	}

	@Test
	void addFavorito_clienteNoVerificado_lanzaUsuarioNoVerificado() {
		cliente = ClienteBuilder.unCliente().email(EMAIL).verificado(false).withId(1L).build();
		stubClienteYPlato();

		assertThatThrownBy(() -> favoritoService.addFavorito(EMAIL, PLATO_ID))
				.isInstanceOf(UsuarioNoVerificadoException.class);
	}

	@Test
	void addFavorito_yaExiste_lanzaFavoritoYaExiste() {
		stubClienteYPlato();
		when(favoritoRepository.existsByClienteAndPlato(cliente, plato)).thenReturn(true);

		assertThatThrownBy(() -> favoritoService.addFavorito(EMAIL, PLATO_ID))
				.isInstanceOf(FavoritoYaExisteException.class);
		verify(favoritoRepository, never()).save(org.mockito.ArgumentMatchers.any());
	}

	@Test
	void removeFavorito_existente_eliminaYDevuelveIds() {
		Favorito favorito = new Favorito(cliente, plato);
		ReflectionTestUtils.setField(favorito, "id", 50L);
		stubClienteYPlato();
		when(favoritoRepository.findByClienteAndPlato(cliente, plato)).thenReturn(Optional.of(favorito));

		FavoritoService.FavoritoResponse response = favoritoService.removeFavorito(EMAIL, PLATO_ID);

		assertThat(response).isEqualTo(new FavoritoService.FavoritoResponse(50L, 1L, PLATO_ID));
		verify(favoritoRepository).delete(favorito);
	}

	@Test
	void removeFavorito_inexistente_lanzaFavoritoNoExiste() {
		stubClienteYPlato();
		when(favoritoRepository.findByClienteAndPlato(cliente, plato)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> favoritoService.removeFavorito(EMAIL, PLATO_ID))
				.isInstanceOf(FavoritoNoExisteException.class);
		verify(favoritoRepository, never()).delete(org.mockito.ArgumentMatchers.any());
	}

	@Test
	void getFavoritoPlatos_clienteInexistente_lanzaUsuarioNotFound() {
		when(clienteRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> favoritoService.getFavoritoPlatos(EMAIL, PageRequest.of(0, 10)))
				.isInstanceOf(UsuarioNotFoundException.class);
	}

	@Test
	void getFavoritoPlatos_existentes_mapeaPaginaConImagenCliente() {
		Pageable pageable = PageRequest.of(1, 5);
		Favorito favorito = new Favorito(cliente, plato);
		when(clienteRepository.findByEmail(EMAIL)).thenReturn(Optional.of(cliente));
		when(favoritoRepository.findAllByClienteWithPlato(cliente, pageable))
				.thenReturn(new PageImpl<>(List.of(favorito), pageable, 6));

		Page<PlatoResponse> response = favoritoService.getFavoritoPlatos(EMAIL, pageable);

		assertThat(response.getTotalElements()).isEqualTo(6);
		assertThat(response.getContent()).singleElement().satisfies(item -> {
			assertThat(item.id()).isEqualTo(PLATO_ID);
			assertThat(item.localId()).isEqualTo(local.getId());
			assertThat(item.imagenUrl()).isEqualTo("/cliente/platos/" + PLATO_ID + "/imagen");
		});
	}

	private void stubClienteYPlato() {
		when(clienteRepository.findByEmail(EMAIL)).thenReturn(Optional.of(cliente));
		when(platoRepository.findById(PLATO_ID)).thenReturn(Optional.of(plato));
	}
}
