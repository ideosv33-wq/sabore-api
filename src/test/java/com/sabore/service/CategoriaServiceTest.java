/*
 * Tests unitarios de CategoriaService: lectura para locales y clientes, CRUD para administrador.
 */
package com.sabore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.categoria.Categoria;
import com.sabore.categoria.CategoriaRepository;
import com.sabore.categoria.CategoriaResponse;
import com.sabore.categoria.CategoriaService;
import com.sabore.categoria.NewCategoriaDTO;
import com.sabore.categoria.UpdateCategoriaDTO;
import com.sabore.enums.Departamento;
import com.sabore.enums.EstadoLocal;
import com.sabore.enums.MetodoPago;
import com.sabore.exception.CategoriaNombreDuplicadoException;
import com.sabore.exception.CategoriaNotFoundException;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.administrador.Administrador;
import com.sabore.usuario.administrador.AdministradorRepository;
import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.cliente.ClienteRepository;
import com.sabore.usuario.local.Local;
import com.sabore.usuario.local.LocalRepository;

@SpringBootTest
@Transactional
class CategoriaServiceTest {

	@Autowired
	private CategoriaService categoriaService;

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private LocalRepository localRepository;

	@Autowired
	private ClienteRepository clienteRepository;

	@Autowired
	private AdministradorRepository administradorRepository;

	@Test
	void createForAdministrador_persisteCategoriaActiva() {
		String adminEmail = persistAdministrador();

		CategoriaResponse response =
				categoriaService.createForAdministrador(adminEmail, new NewCategoriaDTO("Bebidas"));

		assertThat(response.nombre()).isEqualTo("Bebidas");
		assertThat(response.activa()).isTrue();
		assertThat(categoriaRepository.findById(response.id())).isPresent();
	}

	@Test
	void createForAdministrador_nombreDuplicadoCaseInsensitive_lanzaConflict() {
		String adminEmail = persistAdministrador();
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		categoriaRepository.save(new Categoria("Unica" + suffix));

		assertThatThrownBy(() -> categoriaService.createForAdministrador(
						adminEmail, new NewCategoriaDTO("unica" + suffix)))
				.isInstanceOf(CategoriaNombreDuplicadoException.class);
	}

	@Test
	void updateForAdministrador_cambiaNombre() {
		String adminEmail = persistAdministrador();
		Categoria categoria = categoriaRepository.save(new Categoria("Entradas"));

		CategoriaResponse response = categoriaService.updateForAdministrador(
				adminEmail, categoria.getId(), new UpdateCategoriaDTO("Aperitivos"));

		assertThat(response.nombre()).isEqualTo("Aperitivos");
	}

	@Test
	void updateForAdministrador_nombreDuplicadoDeOtra_lanzaConflict() {
		String adminEmail = persistAdministrador();
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		Categoria categoria = categoriaRepository.save(new Categoria("Ensaladas" + suffix));

		assertThatThrownBy(() -> categoriaService.updateForAdministrador(
						adminEmail, categoria.getId(), new UpdateCategoriaDTO("pizzas")))
				.isInstanceOf(CategoriaNombreDuplicadoException.class);
	}

	@Test
	void deactivateForAdministrador_marcaInactivaEIdempotente() {
		String adminEmail = persistAdministrador();
		Categoria categoria = categoriaRepository.save(new Categoria("Sopas"));

		categoriaService.deactivateForAdministrador(adminEmail, categoria.getId());
		assertThat(categoriaRepository.findById(categoria.getId()).orElseThrow().isActiva()).isFalse();

		categoriaService.deactivateForAdministrador(adminEmail, categoria.getId());
		assertThat(categoriaRepository.findById(categoria.getId()).orElseThrow().isActiva()).isFalse();
	}

	@Test
	void deactivateForAdministrador_inexistente_lanzaNotFound() {
		String adminEmail = persistAdministrador();

		assertThatThrownBy(() -> categoriaService.deactivateForAdministrador(adminEmail, 999999L))
				.isInstanceOf(CategoriaNotFoundException.class);
	}

	@Test
	void activateForAdministrador_marcaActivaEIdempotente() {
		String adminEmail = persistAdministrador();
		Categoria categoria = categoriaRepository.save(new Categoria("ParaReactivar"));
		categoria.setActiva(false);
		categoriaRepository.save(categoria);

		CategoriaResponse response =
				categoriaService.activateForAdministrador(adminEmail, categoria.getId());
		assertThat(response.activa()).isTrue();
		assertThat(categoriaRepository.findById(categoria.getId()).orElseThrow().isActiva()).isTrue();

		CategoriaResponse again =
				categoriaService.activateForAdministrador(adminEmail, categoria.getId());
		assertThat(again.activa()).isTrue();
	}

	@Test
	void activateForAdministrador_inexistente_lanzaNotFound() {
		String adminEmail = persistAdministrador();

		assertThatThrownBy(() -> categoriaService.activateForAdministrador(adminEmail, 999999L))
				.isInstanceOf(CategoriaNotFoundException.class);
	}

	@Test
	void activateForAdministrador_conTokenLocal_lanzaForbidden() {
		Local local = persistLocal();
		Categoria categoria = categoriaRepository.save(new Categoria("InactivaForbidden"));
		categoria.setActiva(false);
		categoriaRepository.save(categoria);

		assertThatThrownBy(() -> categoriaService.activateForAdministrador(local.getEmail(), categoria.getId()))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void listActivas_conTokenLocal_excluyeInactivas() {
		Local local = persistLocal();
		Categoria activa = categoriaRepository.save(new Categoria("ActivaTest"));
		Categoria inactiva = categoriaRepository.save(new Categoria("InactivaTest"));
		inactiva.setActiva(false);
		categoriaRepository.save(inactiva);

		var responses = categoriaService.listActivas(local.getEmail());

		assertThat(responses).extracting(CategoriaResponse::nombre).contains(activa.getNombre());
		assertThat(responses).extracting(CategoriaResponse::nombre).doesNotContain(inactiva.getNombre());
	}

	@Test
	void listActivas_conTokenCliente_excluyeInactivas() {
		Cliente cliente = persistCliente();
		Categoria activa = categoriaRepository.save(new Categoria("ActivaCliente"));
		Categoria inactiva = categoriaRepository.save(new Categoria("InactivaCliente"));
		inactiva.setActiva(false);
		categoriaRepository.save(inactiva);

		var responses = categoriaService.listActivas(cliente.getEmail());

		assertThat(responses).extracting(CategoriaResponse::nombre).contains(activa.getNombre());
		assertThat(responses).extracting(CategoriaResponse::nombre).doesNotContain(inactiva.getNombre());
	}

	@Test
	void listAllForAdministrador_incluyeInactivas() {
		String adminEmail = persistAdministrador();
		Categoria inactiva = categoriaRepository.save(new Categoria("OcultaAdmin"));
		inactiva.setActiva(false);
		categoriaRepository.save(inactiva);

		var responses = categoriaService.listAllForAdministrador(adminEmail);

		assertThat(responses).extracting(CategoriaResponse::id).contains(inactiva.getId());
		assertThat(responses.stream()
						.filter(c -> c.id().equals(inactiva.getId()))
						.findFirst()
						.orElseThrow()
						.activa())
				.isFalse();
	}

	@Test
	void createForAdministrador_conTokenLocal_lanzaForbidden() {
		Local local = persistLocal();

		assertThatThrownBy(() -> categoriaService.createForAdministrador(local.getEmail(), new NewCategoriaDTO("Bebidas")))
				.isInstanceOf(AccessDeniedException.class);
	}

	@Test
	void listActivas_conTokenAdmin_lanzaForbidden() {
		String adminEmail = persistAdministrador();

		assertThatThrownBy(() -> categoriaService.listActivas(adminEmail))
				.isInstanceOf(AccessDeniedException.class);
	}

	private String persistAdministrador() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String email = "admin-cat-" + suffix + "@test.com";
		administradorRepository.save(new Administrador(
				email, "$2a$10$dummyhashdummyhashdummyhashdummyhashdummy"));
		return email;
	}

	private Cliente persistCliente() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		long ci = Math.abs(UUID.randomUUID().getMostSignificantBits()) % 100_000_000L;
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		return clienteRepository.save(new Cliente(
				"cliente-cat-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"NombreTest",
				"ApellidoTest",
				ci,
				direccion,
				java.time.LocalDate.of(1990, 1, 1),
				true));
	}

	private Local persistLocal() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String rut = String.format("%012d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000_000_000L);
		Direccion direccion = new Direccion(Departamento.MONTEVIDEO, "Centro", "18 de Julio", 100, 1);
		Local local = new Local(
				"local-cat-" + suffix + "@test.com",
				"$2a$10$dummyhashdummyhashdummyhashdummyhashdummy",
				"LocalCat",
				direccion,
				"Razon Social Cat",
				rut,
				"BROU",
				"12345678",
				Set.of(MetodoPago.EFECTIVO),
				5,
				10f);
		local.setEstaHabilitado(EstadoLocal.HABILITADO);
		return localRepository.save(local);
	}
}
