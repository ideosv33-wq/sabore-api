/*
 * Servicio de categorías globales del catálogo: lectura para locales y CRUD para administrador.
 */
package com.sabore.categoria;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.enums.Rol;
import com.sabore.exception.CategoriaNombreDuplicadoException;
import com.sabore.exception.CategoriaNotFoundException;
import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.usuario.Usuario;
import com.sabore.usuario.UsuarioRepository;

@Service
public class CategoriaService {

	private final CategoriaRepository categoriaRepository;
	private final UsuarioRepository usuarioRepository;

	public CategoriaService(
			CategoriaRepository categoriaRepository,
			UsuarioRepository usuarioRepository) {
		this.categoriaRepository = categoriaRepository;
		this.usuarioRepository = usuarioRepository;
	}

	@Transactional(readOnly = true)
	public List<CategoriaResponse> listActivas(String principalEmail) {
		assertLocalOrCliente(principalEmail);
		return categoriaRepository.findAllByActivaTrueOrderByNombreAsc().stream()
				.map(CategoriaResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<CategoriaResponse> listAllForAdministrador(String principalEmail) {
		assertAdministrador(principalEmail);
		return categoriaRepository.findAllByOrderByNombreAsc().stream()
				.map(CategoriaResponse::from)
				.toList();
	}

	@Transactional
	public CategoriaResponse createForAdministrador(String principalEmail, NewCategoriaDTO request) {
		assertAdministrador(principalEmail);
		String nombre = normalizeNombre(request.nombre());
		assertNombreUnico(nombre, null);
		Categoria categoria = new Categoria(nombre);
		categoria = categoriaRepository.save(categoria);
		return CategoriaResponse.from(categoria);
	}

	@Transactional
	public CategoriaResponse updateForAdministrador(
			String principalEmail, Long id, UpdateCategoriaDTO request) {
		assertAdministrador(principalEmail);
		Categoria categoria = getCategoriaOrThrow(id);
		String nombre = normalizeNombre(request.nombre());
		assertNombreUnico(nombre, id);
		categoria.setNombre(nombre);
		categoria = categoriaRepository.save(categoria);
		return CategoriaResponse.from(categoria);
	}

	@Transactional
	public void deactivateForAdministrador(String principalEmail, Long id) {
		assertAdministrador(principalEmail);
		Categoria categoria = getCategoriaOrThrow(id);
		categoria.setActiva(false);
		categoriaRepository.save(categoria);
	}

	@Transactional
	public CategoriaResponse activateForAdministrador(String principalEmail, Long id) {
		assertAdministrador(principalEmail);
		Categoria categoria = getCategoriaOrThrow(id);
		if (!categoria.isActiva()) {
			categoria.setActiva(true);
			categoria = categoriaRepository.save(categoria);
		}
		return CategoriaResponse.from(categoria);
	}

	private Categoria getCategoriaOrThrow(Long id) {
		return categoriaRepository
				.findById(id)
				.orElseThrow(() -> new CategoriaNotFoundException("Categoría no encontrada: " + id));
	}

	private String normalizeNombre(String nombre) {
		return nombre.trim();
	}

	private void assertNombreUnico(String nombre, Long excludeId) {
		boolean duplicado = excludeId == null
				? categoriaRepository.existsByNombreIgnoreCase(nombre)
				: categoriaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, excludeId);
		if (duplicado) {
			throw new CategoriaNombreDuplicadoException(
					"Ya existe una categoría con el nombre: " + nombre);
		}
	}

	private void assertLocalOrCliente(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		Usuario usuario = usuarioRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado: " + email));
		if (usuario.getRol() != Rol.LOCAL && usuario.getRol() != Rol.CLIENTE) {
			throw new AccessDeniedException("Solo un local o cliente puede acceder a este recurso");
		}
	}

	private void assertAdministrador(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		Usuario usuario = usuarioRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Usuario no encontrado: " + email));
		if (usuario.getRol() != Rol.ADMINISTRADOR) {
			throw new AccessDeniedException("Solo un administrador puede acceder a este recurso");
		}
	}
}
