package com.sabore.postventa;

import com.sabore.enums.EstadoReclamo;
import io.swagger.v3.oas.annotations.media.Schema;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.Instant;

public class ReclamoSimpleResponse {

    @Schema(description = "ID del reclamo", example = "1")
    private Long id;

    @Schema(description = "ID del pedido", example = "5")
    private Long idPedido;

    @Schema(description = "Motivo del reclamo", example = "El pedido llegó incompleto, faltan productos.")
    private String motivo;

    @Schema(description = "Estado del reclamo", example = "EN_ESPERA")
    private EstadoReclamo estadoReclamo;

    @Schema(description = "Nombre del cliente", example = "Juan")
    private String nombreCliente;

    @Schema(description = "Respuesta del local", example = "Se mandó otro delivery")
    private String respuestaLocal;

    @Schema(description = "Fecha del pedido", example = "20/06/2026 15:30:00")
    @JsonFormat(pattern = "dd/MM/yyyy HH:mm:ss", timezone = "America/Montevideo")
    private Instant fechaPedido;





    public ReclamoSimpleResponse(Long id, Long idPedido, String motivo,
                                 EstadoReclamo estadoReclamo,
                                 String nombreCliente,
                                 String respuestaLocal,
                                 Instant fechaPedido){
        this.id = id;
        this.idPedido = idPedido;
        this.motivo = motivo;
        this.estadoReclamo = estadoReclamo;
        this.nombreCliente = nombreCliente;
        this.respuestaLocal = respuestaLocal;
        this.fechaPedido = fechaPedido;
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
    public void setRespuestaLocal(String respuestaLocal) {
        this.respuestaLocal = respuestaLocal;
    }
    public void setFechaPedido(Instant fechaPedido) {
        this.fechaPedido = fechaPedido;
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
    public String getRespuestaLocal() {
        return respuestaLocal;
    }
    public Instant getFechaPedido() {
        return fechaPedido;
    }
}
