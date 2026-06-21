/*
 * Repositorio para la entidad Favorito.
 */
package com.sabore.postventa;

import com.sabore.plato.Plato;
import com.sabore.usuario.cliente.Cliente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import java.util.Optional;

public interface FavoritoRepository extends JpaRepository<Favorito, Long> {

    // Cheque si un cliente tiene un plato favorito
    boolean existsByClienteAndPlato(Cliente cliente, Plato plato);

    // Encuentra todos los favoritos de un cliente
    @Query(value = "SELECT f FROM Favorito f JOIN FETCH f.plato p JOIN FETCH p.local l LEFT JOIN FETCH p.categorias LEFT JOIN FETCH p.promociones WHERE f.cliente = :cliente",
            countQuery = "SELECT COUNT(f) FROM Favorito f WHERE f.cliente = :cliente")
    Page<Favorito> findAllByClienteWithPlato(@Param("cliente") Cliente cliente, Pageable pageable);

    // Elimina el favorito de un cliente
    void deleteByClienteAndPlato(Cliente cliente, Plato plato);

    // Dado cliente y plato, devuelve el favorito
    Optional<Favorito> findByClienteAndPlato(Cliente cliente, Plato plato);
}