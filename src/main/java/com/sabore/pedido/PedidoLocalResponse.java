/*
 * DTO de salida con el detalle de un pedido del cliente: items, montos calculados, método de pago y estados.
 */
package com.sabore.pedido;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sabore.enums.EstadoPago;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.MetodoPago;

import com.sabore.usuario.Direccion;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Detalle de un pedido del cliente")
public record PedidoLocalResponse(
        @Schema(description = "Identificador del pedido") Long id,
        @Schema(description = "Id del cliente que realizó el pedido") Long ClienteId,
        @Schema(description = "Nombre del cliente que realizó el pedido") String nombreCliente,
        @Schema(description = "Email del cliente que realizó el pedido") String emailCliente,
        @Schema(description = "Dirección del cliente que realizó el pedido") Direccion direccionCliente,
        @Schema(description = "Fecha y hora del pedido")
        @JsonFormat(pattern = "dd/MM/yyyy HH:mm:ss", timezone = "America/Montevideo") Instant fecha,
        @Schema(description = "Items del pedido") List<ItemPedidoResponse> items,
        @Schema(description = "Suma de los items del pedido") float subtotal,
        @Schema(description = "Costo de envío calculado por distancia") float costoEnvio,
        @Schema(description = "Monto del cupón aplicado") float cuponAplicado,
        @Schema(description = "Propina incluida en el total") float propina,
        @Schema(description = "Instrucciones del pedido") String instrucciones,
        @Schema(description = "Total a pagar (subtotal + envío + propina − cupón)") float total,
        @Schema(description = "Método de pago elegido") MetodoPago metodoPago,
        @Schema(description = "Estado del ciclo de vida del pedido") EstadoPedido estadoPedido,
        @Schema(description = "Estado del pago asociado al pedido") EstadoPago estadoPago) {


    public static PedidoLocalResponse from(Pedido pedido) {
        List<ItemPedidoResponse> itemsDto = pedido.getItems().stream()
                .map(ItemPedidoResponse::from)
                .toList();
        return new PedidoLocalResponse(
                pedido.getId(),
                pedido.getCliente().getId(),
                pedido.getCliente().getNombre(),
                pedido.getCliente().getEmail(),
                pedido.getCliente().getDireccion(),
                pedido.getFecha(),
                itemsDto,
                pedido.getSubtotal(),
                pedido.getCostoEnvio(),
                pedido.getCuponAplicado(),
                pedido.getPropina(),
                pedido.getInstrucciones(),
                pedido.getTotal(),
                pedido.getMetodoPago(),
                pedido.getEstadoPedido(),
                pedido.getEstadoPago());
    }
}
