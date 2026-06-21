package com.sabore.postventa;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.EstadoReclamo;
import com.sabore.enums.Rol;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.data.domain.Pageable;

@RestController
@RequestMapping("/reclamos")
@Tag(name = "Postventa")
public class ReclamoController {

    private final ReclamoService reclamoService;

    public ReclamoController(ReclamoService reclamoService) {
        this.reclamoService = reclamoService;
    }

    @PostMapping
    @AutorizadoPara(Rol.CLIENTE)
    @Operation(summary = "Agrega un reclamo dado un pedido y un cliente")
    public ReclamoSimpleResponse createReclamo(Authentication authentication,
                                               @RequestBody @Valid NewReclamoDTO newReclamoDTO) {
        return reclamoService.createReclamo(authentication.getName(), newReclamoDTO);
    }

    @GetMapping
    @AutorizadoPara(Rol.LOCAL)
    @Operation(summary = "Obtener los reclamos de un local")
    public Page<ReclamoSimpleResponse> getReclamosLocal(
            Authentication authentication,
            @RequestParam(required = false) EstadoReclamo estado,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {


        Pageable pageable = PageRequest.of(page, size);

        return reclamoService.getReclamosLocal(authentication.getName(), estado, pageable);
    }

    @PutMapping("/{reclamoId}/estado")
    @AutorizadoPara(Rol.LOCAL)
    @Operation(summary = "Actualiza el estado de un reclamo")
    public void updateEstadoReclamo(
            Authentication authentication,
            @PathVariable Long reclamoId,
            @RequestBody @Valid UpdateReclamoDTO updateDTO) {
        reclamoService.updateEstadoReclamo(
                authentication.getName(),
                reclamoId,
                updateDTO.getEstadoReclamo()
        );
    }



    @GetMapping("/{reclamoId}")
    @AutorizadoPara(Rol.CLIENTE)
    @Operation(summary = "Obtener un reclamo del cliente")
    public ReclamoResponse getReclamoForCliente(
            Authentication authentication,
            @PathVariable Long reclamoId) {
        return reclamoService.getReclamoForCliente(authentication.getName(), reclamoId);
    }

    @GetMapping("/local/{reclamoId}")
    @AutorizadoPara(Rol.LOCAL)
    @Operation(summary = "Obtener un reclamo del local")
    public ReclamoResponse getReclamoForLocal(
            Authentication authentication,
            @PathVariable Long reclamoId) {
        return reclamoService.getReclamoForLocal(authentication.getName(), reclamoId);
    }

}
