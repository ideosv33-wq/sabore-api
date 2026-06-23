package com.sabore.postventa;

/* Esta clase relaciona el cliente con el pedido que hizo.
Solo se puede cambiar si el pedido fue aceptado */

import com.sabore.enums.EstadoReclamo;
import com.sabore.pedido.Pedido;
import com.sabore.usuario.cliente.Cliente;
import jakarta.persistence.*;

@Entity
@Table(
        name = "reclamos",
        uniqueConstraints = @UniqueConstraint(name = "uk_reclamos_cliente_pedido",
        columnNames = {"cliente_id", "pedido_id"}
        )
)
public class Reclamo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;

    @Column(nullable = false)
    String motivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoReclamo estadoReclamo = EstadoReclamo.EN_ESPERA;

    @Column(nullable = false)
    String respuestaLocal;

    public Reclamo() {
    }

    public Reclamo(Cliente cliente, Pedido pedido, String motivo, String respuestaLocal) {
        this.cliente = cliente;
        this.pedido = pedido;
        this.motivo = motivo;
        this.respuestaLocal = respuestaLocal;
    }

    public Long getId() {
        return id;
    }
    public Cliente getCliente() {
        return cliente;
    }
    public Pedido getPedido() {
        return pedido;
    }
    public String getMotivo() {
        return motivo;
    }
    public EstadoReclamo getEstadoReclamo() {
        return estadoReclamo;
    }
    public String getRespuestaLocal() {
        return respuestaLocal;
    }

    public void setEstadoReclamo(EstadoReclamo estadoReclamo) {
        this.estadoReclamo = estadoReclamo;
    }

    public void setRespuestaLocal(String respuestaLocal) {
        this.respuestaLocal = respuestaLocal;
    }
}
