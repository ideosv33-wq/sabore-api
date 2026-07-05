/*
 * Tests unitarios del aspecto que hace cumplir @AutorizadoPara: verifica el gate de rol
 * (permitido, denegado, público, sin roles, sin autenticación, usuario inexistente).
 */
package com.sabore.config.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;
import com.sabore.usuario.Usuario;
import com.sabore.usuario.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class AutorizacionAspectTest {

	@Mock
	private UsuarioRepository usuarioRepository;

	@InjectMocks
	private AutorizacionAspect aspect;

	@AfterEach
	void limpiarContexto() {
		SecurityContextHolder.clearContext();
	}

	// Métodos-fixture: sirven solo para obtener instancias reales de @AutorizadoPara por reflexión.
	@AutorizadoPara(Rol.LOCAL)
	private void soloLocal() {
	}

	@AutorizadoPara({ Rol.LOCAL, Rol.CLIENTE })
	private void localOCliente() {
	}

	@AutorizadoPara(publico = true)
	private void publico() {
	}

	@AutorizadoPara({})
	private void sinRoles() {
	}

	@Test
	void publico_noRequiereAutenticacion() throws Exception {
		assertThatCode(() -> aspect.verificarAutorizacion(anotacion("publico")))
				.doesNotThrowAnyException();
	}

	@Test
	void sinRolesDeclarados_noRestringe() throws Exception {
		assertThatCode(() -> aspect.verificarAutorizacion(anotacion("sinRoles")))
				.doesNotThrowAnyException();
	}

	@Test
	void sinAutenticacion_lanzaAccessDenied() throws Exception {
		assertThatThrownBy(() -> aspect.verificarAutorizacion(anotacion("soloLocal")))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void rolIncorrecto_lanzaAccessDenied() throws Exception {
		autenticar("cliente@test.com");
		Usuario cliente = usuarioConRol(Rol.CLIENTE);
		when(usuarioRepository.findByEmail("cliente@test.com")).thenReturn(Optional.of(cliente));

		assertThatThrownBy(() -> aspect.verificarAutorizacion(anotacion("soloLocal")))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void rolCorrecto_noLanza() throws Exception {
		autenticar("local@test.com");
		Usuario local = usuarioConRol(Rol.LOCAL);
		when(usuarioRepository.findByEmail("local@test.com")).thenReturn(Optional.of(local));

		assertThatCode(() -> aspect.verificarAutorizacion(anotacion("soloLocal")))
				.doesNotThrowAnyException();
	}

	@Test
	void rolIncluidoEnConjunto_noLanza() throws Exception {
		autenticar("cliente@test.com");
		Usuario cliente = usuarioConRol(Rol.CLIENTE);
		when(usuarioRepository.findByEmail("cliente@test.com")).thenReturn(Optional.of(cliente));

		assertThatCode(() -> aspect.verificarAutorizacion(anotacion("localOCliente")))
				.doesNotThrowAnyException();
	}

	@Test
	void usuarioInexistente_lanzaAccessDenied() throws Exception {
		autenticar("fantasma@test.com");
		when(usuarioRepository.findByEmail("fantasma@test.com")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> aspect.verificarAutorizacion(anotacion("soloLocal")))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void emailConMayusculasYEspacios_seNormalizaParaElLookup() throws Exception {
		autenticar("  LOCAL@test.com  ");
		Usuario local = usuarioConRol(Rol.LOCAL);
		when(usuarioRepository.findByEmail("local@test.com")).thenReturn(Optional.of(local));

		assertThatCode(() -> aspect.verificarAutorizacion(anotacion("soloLocal")))
				.doesNotThrowAnyException();
	}

	private AutorizadoPara anotacion(String metodo) throws NoSuchMethodException {
		return getClass().getDeclaredMethod(metodo).getAnnotation(AutorizadoPara.class);
	}

	private void autenticar(String email) {
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken(email, null));
	}

	private Usuario usuarioConRol(Rol rol) {
		Usuario usuario = mock(Usuario.class);
		when(usuario.getRol()).thenReturn(rol);
		return usuario;
	}
}
