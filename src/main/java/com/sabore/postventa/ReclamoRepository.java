package com.sabore.postventa;

import com.sabore.enums.EstadoReclamo;
import com.sabore.pedido.Pedido;
import com.sabore.usuario.cliente.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;

import java.time.LocalDateTime;
import java.util.Optional;

public interface ReclamoRepository extends JpaRepository<Reclamo, Long> {

    Optional<Reclamo> findByClienteAndPedido(Cliente cliente, Pedido pedido);

    @Query(
            value = """
            SELECT r FROM Reclamo r
            JOIN r.pedido p
            JOIN r.cliente c
            WHERE p.local.id = :localId
              AND p.fecha >= :inicio
              AND p.fecha < :fin
            ORDER BY p.fecha DESC, r.id DESC
            """,
            countQuery = """
            SELECT COUNT(r) FROM Reclamo r
            JOIN r.pedido p
            WHERE p.local.id = :localId
              AND p.fecha >= :inicio
              AND p.fecha < :fin
            """)
    Page<Reclamo> findByLocalIdAndPeriodo(@Param("localId") Long localId,
                                          @Param("inicio") LocalDateTime inicio,
                                          @Param("fin") LocalDateTime fin,
                                          Pageable pageable);

    @Query(
            value = """
            SELECT r FROM Reclamo r
            JOIN r.pedido p
            JOIN r.cliente c
            WHERE p.local.id = :localId
              AND (:estado IS NULL OR r.estadoReclamo = :estado)
            ORDER BY r.id DESC
            """,
            countQuery = """
            SELECT COUNT(r) FROM Reclamo r
            JOIN r.pedido p
            WHERE p.local.id = :localId
              AND (:estado IS NULL OR r.estadoReclamo = :estado)
            """)
    Page<Reclamo> findByPedidoLocalId(@Param("localId") Long localId,
                                      @Param("estado") EstadoReclamo estado,
                                      Pageable pageable);

    @Query(
            value = """
            SELECT r FROM Reclamo r
            WHERE r.cliente.id = :clienteId
              AND (:estado IS NULL OR r.estadoReclamo = :estado)
            ORDER BY r.id DESC
            """,
            countQuery = """
            SELECT COUNT(r) FROM Reclamo r
            WHERE r.cliente.id = :clienteId
              AND (:estado IS NULL OR r.estadoReclamo = :estado)
            """)
    Page<Reclamo> findByClienteId(@Param("clienteId") Long clienteId,
                                  @Param("estado") EstadoReclamo estado,
                                  Pageable pageable);

    @Query("SELECT r FROM Reclamo r WHERE r.id = :reclamoId AND r.cliente.id = :clienteId")
    Optional<Reclamo> findByIdAndClienteId(@Param("reclamoId") Long reclamoId, @Param("clienteId") Long clienteId);

    @Query("SELECT r FROM Reclamo r WHERE r.id = :reclamoId AND r.pedido.local.id = :localId")
    Optional<Reclamo> findByIdAndLocalId(@Param("reclamoId") Long reclamoId, @Param("localId") Long localId);

    @Query("SELECT DISTINCT r FROM Reclamo r " +
            "JOIN FETCH r.cliente c " +
            "JOIN FETCH r.pedido p " +
            "JOIN FETCH p.local l " +
            "LEFT JOIN FETCH p.items i " +
            "LEFT JOIN FETCH i.plato " +
            "WHERE r.id = :reclamoId AND r.cliente.id = :clienteId")
    Optional<Reclamo> findByIdAndClienteIdWithItems(@Param("reclamoId") Long reclamoId,
                                                    @Param("clienteId") Long clienteId);

    @Query("SELECT DISTINCT r FROM Reclamo r " +
            "JOIN FETCH r.cliente c " +
            "JOIN FETCH r.pedido p " +
            "JOIN FETCH p.local l " +
            "LEFT JOIN FETCH p.items i " +
            "LEFT JOIN FETCH i.plato " +
            "WHERE r.id = :reclamoId AND r.pedido.local.id = :localId")
    Optional<Reclamo> findByIdAndLocalIdWithItems(@Param("reclamoId") Long reclamoId,
                                                  @Param("localId") Long localId);
}