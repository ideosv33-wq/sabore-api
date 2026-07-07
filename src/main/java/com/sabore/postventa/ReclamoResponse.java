package com.sabore.postventa;

import com.sabore.enums.EstadoReclamo;
import com.sabore.pedido.ItemPedidoResponse;
import io.swagger.v3.oas.annotations.media.Schema;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.Instant;
import java.util.List;

@Schema(description = "Respuesta detallada de un reclamo")
public class ReclamoResponse {

    @Schema(description = "ID del reclamo", example = "1")
    private Long id;

    @Schema(description = "Motivo del reclamo", example = "El pedido llegó incompleto, faltan productos.")
    private String motivo;

    @Schema(description = "Estado del reclamo", example = "EN_ESPERA")
    private EstadoReclamo estadoReclamo;

    @Schema(description = "ID del pedido", example = "5")
    private Long idPedido;

    @Schema(description = "Nombre del cliente", example = "Juan")
    private String nombreCliente;

    @Schema(description = "Total del pedido", example = "1500.50")
    private float totalPedido;

    @Schema(description = "Fecha del pedido", example = "20/06/2026 15:30:00")
    @JsonFormat(pattern = "dd/MM/yyyy HH:mm:ss", timezone = "America/Montevideo")
    private Instant fechaPedido;

    @Schema(description = "Respuesta del local", example = "Se mandó otro delivery")
    private String respuestaLocal;

    @Schema(description = "Items del pedido")
    private List<ItemPedidoResponse> items;

    public ReclamoResponse(Long id, String motivo, EstadoReclamo estadoReclamo,
                           Long idPedido, String nombreCliente,
                           float totalPedido, Instant fechaPedido,
                           List<ItemPedidoResponse> items) {
        this.id = id;
        this.motivo = motivo;
        this.estadoReclamo = estadoReclamo;
        this.idPedido = idPedido;
        this.nombreCliente = nombreCliente;
        this.totalPedido = totalPedido;
        this.fechaPedido = fechaPedido;
        this.items = items;
    }

    public Long getId() { return id; }
    public String getMotivo() { return motivo; }
    public EstadoReclamo getEstadoReclamo() { return estadoReclamo; }
    public Long getIdPedido() { return idPedido; }
    public String getNombreCliente() { return nombreCliente; }
    public float getTotalPedido() { return totalPedido; }
    public Instant getFechaPedido() { return fechaPedido; }
    public List<ItemPedidoResponse> getItems() { return items; }
    public String getRespuestaLocal() {
        return respuestaLocal;
    }
}