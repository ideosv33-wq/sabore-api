/*
 * Controlador REST del menú de platos del local autenticado (/locales/yo/platos).
 */
package com.sabore.controller;

import java.util.List;


import com.sabore.dto.plato.FilterPlatoClienteDTO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.dto.plato.FilterPlatoDTO;
import com.sabore.dto.plato.PlatoResponse;
import com.sabore.model.enums.Rol;
import com.sabore.service.PlatoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;


@RestController
@RequestMapping("/cliente")
@Tag(name = "Platos del local", description = "Menú de platos del local autenticado (CU-L2)")
public class PlatoClienteController {

    private final PlatoService platoService;

    public PlatoClienteController(PlatoService platoService) {
        this.platoService = platoService;
    }


    @AutorizadoPara(publico = true)
    @PostMapping("/platos")
    @Operation(summary = "Listar platos por filtro", description = "Lista el menú del local autenticado; filtro opcional estaDisponible.")
    public List<PlatoResponse> getByFilter(@Valid @RequestBody FilterPlatoClienteDTO filter) {
        return platoService.getByFilter(filter);
    }

    @PostMapping("/plato")
    @AutorizadoPara(publico = true)
    @Operation(summary = "Listar platos", description = "Lista el menú del local autenticado; filtro opcional estaDisponible.")
    public PlatoResponse getPlato(Long idPlato) {

        return platoService.getById(idPlato);
    }

}