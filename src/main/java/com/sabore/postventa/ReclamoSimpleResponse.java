package com.sabore.postventa;

import com.sabore.enums.EstadoReclamo;

public class ReclamoSimpleResponse {

    private Long id;
    private Long idPedido;
    private String motivo;
    private EstadoReclamo estadoReclamo;
    private String nombreCliente;

    public ReclamoSimpleResponse(Long id, Long idPedido, String motivo,
                                 EstadoReclamo estadoReclamo,
                                 String nombreCliente){
        this.id = id;
        this.idPedido = idPedido;
        this.motivo = motivo;
        this.estadoReclamo = estadoReclamo;
        this.nombreCliente = nombreCliente;
    }

    public void setId(Long id) {
        this.id = id;
    }
    public void setIdCliente(Long idCliente) {
    }
    public void setIdPedido(Long idPedido) {
        this.idPedido = idPedido;
    }
    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }
    public void setEstadoReclamo(EstadoReclamo estadoReclamo) {
        this.estadoReclamo = estadoReclamo;
    }
    public void setNombreCliente(String nombreCliente) {
        this.nombreCliente = nombreCliente;
    }

    public Long getId() {
        return id;
    }
    public Long getIdPedido() {
        return idPedido;
    }
    public String getMotivo() {
        return motivo;
    }
    public EstadoReclamo getEstadoReclamo() {
        return estadoReclamo;
    }
    public String getNombreCliente() {
        return nombreCliente;
    }
}
