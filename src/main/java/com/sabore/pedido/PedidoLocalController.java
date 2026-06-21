package com.sabore.pedido;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.repository.query.Param;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
    public List<PedidoLocalResponse> getPedidosLocal(@ModelAttribute FilterPedidoDTO filter, @AuthenticationPrincipal String email) {
        return pedidoService.getPedidosLocalByFilter(email, filter);
    }

    @PostMapping("/{id}/accept")
    @AutorizadoPara(Rol.LOCAL)
    public void acceptPedido(@RequestParam Long pedidoId,
                                                  @RequestParam Long demoraEstimada,
                                                  @AuthenticationPrincipal String email) throws Exception{
        pedidoService.acceptPedido(email, pedidoId, demoraEstimada);
    }



}