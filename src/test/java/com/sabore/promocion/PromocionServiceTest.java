/*
 * Unitario de PromocionService: ejercita el CRUD de promociones del local autenticado,
 * el control de acceso (solo rol LOCAL), la operatividad del local, la validación de
 * fechas y el update parcial (campos opcionales). Mockea los repositorios: sin Spring,
 * sin BD.
 */
package com.sabore.promocion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import com.sabore.enums.DiaSemana;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.Rol;
import com.sabore.exception.LocalNoHabilitadoException;
import com.sabore.exception.PromocionFechasInvalidasException;
import com.sabore.exception.PromocionNotFoundException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.support.LocalBuilder;
import com.sabore.support.PromocionBuilder;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PromocionServiceTest {

	@Mock private PromocionRepository promocionRepository;
	@Mock private LocalRepository localRepository;

	@InjectMocks private PromocionService promocionService;

	private static final String LOCAL_EMAIL = "local@test.com";
	private static final long LOCAL_ID = 10L;
	private static final long PROMO_ID = 100L;
	private static final LocalDate INICIO = LocalDate.of(2026, 6, 1);
	private static final LocalDate FIN = LocalDate.of(2026, 6, 30);

	private Local local;

	@BeforeEach
	void setUp() {
		local = LocalBuilder.unLocal().withId(LOCAL_ID).email(LOCAL_EMAIL).build();
	}

	// ── createPromocion ────────────────────────────────────────────────────

	@Test
	void createPromocion_localOperativoYFechasValidas_guarda() {
		NewPromocionDTO dto = new NewPromocionDTO(INICIO, FIN, DiaSemana.VIERNES, 20);
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(promocionRepository.save(any(Promocion.class))).thenAnswer(inv -> {
			Promocion p = inv.getArgument(0);
			ReflectionTestUtils.setField(p, "id", PROMO_ID);
			return p;
		});

		PromocionResponse response = promocionService.createPromocion(LOCAL_EMAIL, dto);

		assertThat(response.id()).isEqualTo(PROMO_ID);
		assertThat(response.localId()).isEqualTo(LOCAL_ID);
		assertThat(response.fechaInicio()).isEqualTo(INICIO);
		assertThat(response.fechaFin()).isEqualTo(FIN);
		assertThat(response.diaAplica()).isEqualTo(DiaSemana.VIERNES);
		assertThat(response.porcentajeDescuento()).isEqualTo(20);
		verify(promocionRepository).save(any(Promocion.class));
	}

	@Test
	void createPromocion_localNoExiste_lanzaUsuarioNotFound() {
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> promocionService.createPromocion(
				LOCAL_EMAIL, new NewPromocionDTO(INICIO, FIN, null, 20)))
				.isInstanceOf(UsuarioNotFoundException.class);
		verify(promocionRepository, never()).save(any());
	}

	@Test
	void createPromocion_rolNoLocal_lanzaAccessDenied() {
		ReflectionTestUtils.setField(local, "rol", Rol.CLIENTE);
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));

		assertThatThrownBy(() -> promocionService.createPromocion(
				LOCAL_EMAIL, new NewPromocionDTO(INICIO, FIN, null, 20)))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void createPromocion_localBloqueado_lanzaLocalNoHabilitado() {
		Local bloqueado = LocalBuilder.unLocal().withId(LOCAL_ID).email(LOCAL_EMAIL)
				.estaHabilitado(EstadoLocal.BLOQUEADO).build();
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(bloqueado));

		assertThatThrownBy(() -> promocionService.createPromocion(
				LOCAL_EMAIL, new NewPromocionDTO(INICIO, FIN, null, 20)))
				.isInstanceOf(LocalNoHabilitadoException.class);
	}

	@Test
	void createPromocion_fechaFinAntesDeInicio_lanzaFechasInvalidas() {
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));

		assertThatThrownBy(() -> promocionService.createPromocion(
				LOCAL_EMAIL, new NewPromocionDTO(FIN, INICIO, null, 20)))
				.isInstanceOf(PromocionFechasInvalidasException.class);
		verify(promocionRepository, never()).save(any());
	}

	// ── listPromocionesForOwner ────────────────────────────────────────────

	@Test
	void listPromocionesForOwner_devuelveListaMapeada() {
		Promocion p1 = PromocionBuilder.unaPromocion(local).withId(1L).porcentajeDescuento(10).build();
		Promocion p2 = PromocionBuilder.unaPromocion(local).withId(2L).porcentajeDescuento(25).build();
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(promocionRepository.findByLocalIdOrderByFechaInicioDesc(LOCAL_ID)).thenReturn(List.of(p1, p2));

		List<PromocionResponse> result = promocionService.listPromocionesForOwner(LOCAL_EMAIL);

		assertThat(result).hasSize(2);
		assertThat(result).extracting(PromocionResponse::porcentajeDescuento).containsExactly(10, 25);
	}

	// ── getPromocionByIdForOwner ───────────────────────────────────────────

	@Test
	void getPromocionByIdForOwner_existente_devuelveResponse() {
		Promocion promocion = PromocionBuilder.unaPromocion(local).withId(PROMO_ID).porcentajeDescuento(30).build();
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(promocionRepository.findByIdAndLocalId(PROMO_ID, LOCAL_ID)).thenReturn(Optional.of(promocion));

		PromocionResponse response = promocionService.getPromocionByIdForOwner(LOCAL_EMAIL, PROMO_ID);

		assertThat(response.id()).isEqualTo(PROMO_ID);
		assertThat(response.porcentajeDescuento()).isEqualTo(30);
	}

	@Test
	void getPromocionByIdForOwner_noExiste_lanzaPromocionNotFound() {
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(promocionRepository.findByIdAndLocalId(PROMO_ID, LOCAL_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> promocionService.getPromocionByIdForOwner(LOCAL_EMAIL, PROMO_ID))
				.isInstanceOf(PromocionNotFoundException.class);
	}

	// ── updatePromocionForOwner ────────────────────────────────────────────

	@Test
	void updatePromocionForOwner_todosLosCampos_actualizaYGuarda() {
		Promocion promocion = PromocionBuilder.unaPromocion(local).withId(PROMO_ID)
				.fechaInicio(INICIO).fechaFin(FIN).diaAplica(null).porcentajeDescuento(10).build();
		UpdatePromocionDTO dto = new UpdatePromocionDTO();
		dto.setFechaInicio(LocalDate.of(2026, 6, 5));
		dto.setFechaFin(LocalDate.of(2026, 6, 25));
		dto.setDiaAplica(DiaSemana.LUNES);
		dto.setPorcentajeDescuento(50);
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(promocionRepository.findByIdAndLocalId(PROMO_ID, LOCAL_ID)).thenReturn(Optional.of(promocion));
		when(promocionRepository.save(any(Promocion.class))).thenAnswer(inv -> inv.getArgument(0));

		PromocionResponse response = promocionService.updatePromocionForOwner(LOCAL_EMAIL, PROMO_ID, dto);

		assertThat(response.fechaInicio()).isEqualTo(LocalDate.of(2026, 6, 5));
		assertThat(response.fechaFin()).isEqualTo(LocalDate.of(2026, 6, 25));
		assertThat(response.diaAplica()).isEqualTo(DiaSemana.LUNES);
		assertThat(response.porcentajeDescuento()).isEqualTo(50);
	}

	@Test
	void updatePromocionForOwner_sinCambios_mantieneValores() {
		Promocion promocion = PromocionBuilder.unaPromocion(local).withId(PROMO_ID)
				.fechaInicio(INICIO).fechaFin(FIN).diaAplica(DiaSemana.MARTES).porcentajeDescuento(15).build();
		UpdatePromocionDTO dto = new UpdatePromocionDTO(); // todo null / no specified
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(promocionRepository.findByIdAndLocalId(PROMO_ID, LOCAL_ID)).thenReturn(Optional.of(promocion));
		when(promocionRepository.save(any(Promocion.class))).thenAnswer(inv -> inv.getArgument(0));

		PromocionResponse response = promocionService.updatePromocionForOwner(LOCAL_EMAIL, PROMO_ID, dto);

		assertThat(response.fechaInicio()).isEqualTo(INICIO);
		assertThat(response.fechaFin()).isEqualTo(FIN);
		assertThat(response.diaAplica()).isEqualTo(DiaSemana.MARTES);
		assertThat(response.porcentajeDescuento()).isEqualTo(15);
	}

	@Test
	void updatePromocionForOwner_noExiste_lanzaPromocionNotFound() {
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(promocionRepository.findByIdAndLocalId(PROMO_ID, LOCAL_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> promocionService.updatePromocionForOwner(
				LOCAL_EMAIL, PROMO_ID, new UpdatePromocionDTO()))
				.isInstanceOf(PromocionNotFoundException.class);
	}

	@Test
	void updatePromocionForOwner_localBloqueado_lanzaLocalNoHabilitado() {
		Local bloqueado = LocalBuilder.unLocal().withId(LOCAL_ID).email(LOCAL_EMAIL)
				.estaHabilitado(EstadoLocal.BLOQUEADO).build();
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(bloqueado));

		assertThatThrownBy(() -> promocionService.updatePromocionForOwner(
				LOCAL_EMAIL, PROMO_ID, new UpdatePromocionDTO()))
				.isInstanceOf(LocalNoHabilitadoException.class);
	}

	@Test
	void updatePromocionForOwner_fechasInvalidasTrasMerge_lanzaFechasInvalidas() {
		Promocion promocion = PromocionBuilder.unaPromocion(local).withId(PROMO_ID)
				.fechaInicio(INICIO).fechaFin(FIN).porcentajeDescuento(15).build();
		UpdatePromocionDTO dto = new UpdatePromocionDTO();
		dto.setFechaFin(LocalDate.of(2026, 5, 1)); // antes del inicio existente
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(promocionRepository.findByIdAndLocalId(PROMO_ID, LOCAL_ID)).thenReturn(Optional.of(promocion));

		assertThatThrownBy(() -> promocionService.updatePromocionForOwner(LOCAL_EMAIL, PROMO_ID, dto))
				.isInstanceOf(PromocionFechasInvalidasException.class);
		verify(promocionRepository, never()).save(any());
	}

	// ── deletePromocionForOwner ────────────────────────────────────────────

	@Test
	void deletePromocionForOwner_existente_borra() {
		Promocion promocion = PromocionBuilder.unaPromocion(local).withId(PROMO_ID).build();
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(promocionRepository.findByIdAndLocalId(PROMO_ID, LOCAL_ID)).thenReturn(Optional.of(promocion));

		promocionService.deletePromocionForOwner(LOCAL_EMAIL, PROMO_ID);

		verify(promocionRepository).delete(promocion);
	}

	@Test
	void deletePromocionForOwner_noExiste_lanzaPromocionNotFound() {
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(promocionRepository.findByIdAndLocalId(PROMO_ID, LOCAL_ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> promocionService.deletePromocionForOwner(LOCAL_EMAIL, PROMO_ID))
				.isInstanceOf(PromocionNotFoundException.class);
		verify(promocionRepository, never()).delete(any());
	}

	@Test
	void deletePromocionForOwner_localBloqueado_lanzaLocalNoHabilitado() {
		Local bloqueado = LocalBuilder.unLocal().withId(LOCAL_ID).email(LOCAL_EMAIL)
				.estaHabilitado(EstadoLocal.BLOQUEADO).build();
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(bloqueado));

		assertThatThrownBy(() -> promocionService.deletePromocionForOwner(LOCAL_EMAIL, PROMO_ID))
				.isInstanceOf(LocalNoHabilitadoException.class);
	}

	// ── getLocalByEmailOrDeny (normalización) ──────────────────────────────

	@Test
	void getLocalByEmailOrDeny_normalizaEmailConMayusculasYEspacios() {
		when(localRepository.findByEmail(LOCAL_EMAIL)).thenReturn(Optional.of(local));
		when(promocionRepository.findByLocalIdOrderByFechaInicioDesc(LOCAL_ID)).thenReturn(List.of());

		promocionService.listPromocionesForOwner("  Local@Test.com  ");

		verify(localRepository).findByEmail(LOCAL_EMAIL);
	}
}
