/*
 * Relación de favoritos entre un cliente y un plato.
 */
package com.sabore.postventa;

import com.sabore.plato.Plato;
import com.sabore.usuario.cliente.Cliente;
import jakarta.persistence.*;

@Entity
@Table(
        name = "favoritos",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_favoritos_cliente_plato",
                columnNames = {"cliente_id", "plato_id"}
        )
)
public class Favorito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plato_id", nullable = false)
    private Plato plato;

    protected Favorito() {
    }

    public Favorito(Cliente cliente, Plato plato) {
        this.cliente = cliente;
        this.plato = plato;
    }

    public Long getId() {
        return id;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public Plato getPlato() {
        return plato;
    }
}