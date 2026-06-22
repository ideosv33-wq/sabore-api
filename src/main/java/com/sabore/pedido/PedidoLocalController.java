package com.sabore.pedido;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.EstadoPedido;
import com.sabore.enums.PeriodoHistorialPedido;
import com.sabore.enums.Rol;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/locales/yo/pedidos")
@Tag(name = "Pedidos del local", description = "Consultar y gestionar pedidos realizados al local autenticado")
public class PedidoLocalController {

    private final PedidoService pedidoService;

    public PedidoLocalController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @GetMapping
    @AutorizadoPara(Rol.LOCAL)
    @Operation(
            summary = "Listar pedidos.",
            description = "Historial paginado del cliente autenticado. Filtros opcionales: estadoPedido, "
                    + "periodo (ULTIMA_SEMANA, ULTIMOS_15_DIAS, ULTIMO_MES, ULTIMOS_3_MESES) y "
                    + "nombreLocal (subcadena case-insensitive). Orden: fecha descendente.")
    public ResponseEntity<Page<PedidoLocalResponse>> getPedidosLocal(@AuthenticationPrincipal String email,
                                                                     @RequestParam(required = false) EstadoPedido estadoPedido,
                                                                     @RequestParam(required = false) PeriodoHistorialPedido periodo,
                                                                     @RequestParam(required = false, defaultValue = "") String nombreCliente,
                                                                     @RequestParam(defaultValue = "0") int page,
                                                                     @RequestParam(defaultValue = "20") int size) {
        FilterPedidoDTO filtro = new FilterPedidoDTO();
        filtro.setEstadoPedido(estadoPedido);
        filtro.setPeriodo(periodo);
        filtro.setNombreLocal(nombreCliente);
        Pageable pageable = PageRequest.of(page, size);

        return ResponseEntity.ok(pedidoService.getPedidosLocalByFilter(email, filtro, pageable));
    }

    @PostMapping("/locales/yo/pedidos/{id}")
    @AutorizadoPara(Rol.LOCAL)
    @Operation(
            summary = "Obtener pedido.",
            description = "Obtiene el detalle del pedido.")
    public PedidoLocalResponse getPedidoId(@PathVariable("id") Long pedidoId,
                             @AuthenticationPrincipal String email) {
        return pedidoService.getPedidoLocal(pedidoId);
    }


    @PostMapping("/{id}/accept")
    @AutorizadoPara(Rol.LOCAL)
    @Operation(
            summary = "Aceptar pedido.",
            description = "Acepta pedido modificando su estado a EN_PREPARACION. Notifica por mail con comprobante adjunto"
    )
    public void acceptPedido(@PathVariable("id") Long pedidoId,
                             @RequestParam Long demoraEstimada,
                             @AuthenticationPrincipal String email) throws Exception {
        pedidoService.acceptPedido(email, pedidoId, demoraEstimada);
    }

    @PostMapping("/{id}/reject")
    @AutorizadoPara(Rol.LOCAL)
    @Operation(
            summary = "Rechazar pedido.",
            description = "Rechaza pedido modificando su estado a RECHAZADO. " +
                    "Reembolsa al ciente TOTAL + Cupon aplicado." +
                    "Notifica por mail rechazo y reembolso."
    )
    public void rejectPedido(@PathVariable("id") Long pedidoId,
                             @AuthenticationPrincipal String email) {
        pedidoService.rejectPedido(email, pedidoId);
    }


}