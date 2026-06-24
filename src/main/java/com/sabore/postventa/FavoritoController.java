package com.sabore.postventa;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;
import com.sabore.plato.PlatoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/clientes/favoritos")
@Tag(name = "Postventa", description = "Favoritos, reclamos y métricas del cliente y del local")
public class FavoritoController {

    private final FavoritoService favoritoService;

    public FavoritoController(FavoritoService favoritoService) {
        this.favoritoService = favoritoService;
    }

    @PostMapping
    @AutorizadoPara(Rol.CLIENTE)
    @Operation(summary = "Agregar un plato a favoritos", description = "Marca un plato como favorito para el cliente autenticado. Valida disponibilidad, estado del local y verificación del cliente.")
    public FavoritoService.FavoritoResponse addFavorito(Authentication authentication, @RequestParam Long platoId) {
        return favoritoService.addFavorito(authentication.getName(), platoId);
    }

    @DeleteMapping
    @AutorizadoPara(Rol.CLIENTE)
    @Operation(summary = "Eliminar un plato de favoritos", description = "Quita un plato de la lista de favoritos del cliente autenticado.")
    public FavoritoService.FavoritoResponse removeFavorito(Authentication authentication, @RequestParam Long platoId) {
        return favoritoService.removeFavorito(authentication.getName(), platoId);
    }


    @GetMapping
    @AutorizadoPara(Rol.CLIENTE)
    @Operation(summary = "Obtener todos los platos favoritos (paginado)")
    public Page<PlatoResponse> getFavorites(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        return favoritoService.getFavoritoPlatos(authentication.getName(), pageable);
    }
}