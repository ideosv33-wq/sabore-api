/*
 * Servicio de lectura de categorías globales del catálogo (solo rol LOCAL).
 */
package com.sabore.categoria;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sabore.exception.UsuarioNotFoundException;
import com.sabore.usuario.local.Local;
import com.sabore.enums.Rol;
import com.sabore.usuario.local.LocalRepository;

@Service
public class CategoriaService {

	private final CategoriaRepository categoriaRepository;
	private final LocalRepository localRepository;

	public CategoriaService(CategoriaRepository categoriaRepository, LocalRepository localRepository) {
		this.categoriaRepository = categoriaRepository;
		this.localRepository = localRepository;
	}

	@Transactional(readOnly = true)
	public List<CategoriaResponse> listAllForLocal(String principalEmail) {
		assertLocalByEmail(principalEmail);
		return categoriaRepository.findAllByOrderByNombreAsc().stream()
				.map(CategoriaResponse::from)
				.toList();
	}

	private void assertLocalByEmail(String principalEmail) {
		String email = principalEmail.trim().toLowerCase();
		Local local = localRepository
				.findByEmail(email)
				.orElseThrow(() -> new UsuarioNotFoundException("Local no encontrado: " + email));
		if (local.getRol() != Rol.LOCAL) {
			throw new AccessDeniedException("Solo un local puede acceder a este recurso");
		}
	}
}
