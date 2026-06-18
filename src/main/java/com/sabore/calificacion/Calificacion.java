package com.sabore.calificacion;

import com.sabore.usuario.cliente.Cliente;
import com.sabore.usuario.local.Local;
import jakarta.persistence.*;

import java.nio.channels.NonWritableChannelException;
import java.util.Date;

@Entity
@Table(name = "calificaciones")
public class Calificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name = "fecha", nullable = false)
    private Date fecha;

    @Column(name = "valor", nullable = false)
    private int valor;

    @Column(name = "descripcion", nullable = true)
    private String descripcion;

    // ------ RELACIONES ----------

    @ManyToOne
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne
    @JoinColumn(name = "local_id", nullable = false)
    private Local local;

    public Calificacion(){}


    public Calificacion(int valor, String descripcion, Local local, Cliente cliente) {
        this.fecha = new Date();
        this.valor = valor;
        this.descripcion = descripcion;
        this.local = local;
        this.cliente = cliente;
    }

    public Calificacion(int id, Date fecha, int valor, String descripcion, Local local, Cliente cliente) {
        this.id = id;
        this.fecha = fecha;
        this.valor = valor;
        this.descripcion = descripcion;
        this.local = local;
        this.cliente = cliente;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Date getFecha() {
        return fecha;
    }

    public void setFecha(Date fecha) {
        this.fecha = fecha;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public int getValor() {
        return valor;
    }

    public void setValor(int valor) {
        this.valor = valor;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public Local getLocal() {
        return local;
    }

    public void setLocal(Local local) {
        this.local = local;
    }
}