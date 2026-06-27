/*
 * Controlador REST del cliente: búsqueda y filtrado de locales (CU-C7).
 */
package com.sabore.usuario.cliente;

import com.sabore.enums.LocalOrdenamiento;
import com.sabore.usuario.local.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.Rol;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

@RestController
@RequestMapping("/cliente")
@Tag(name = "Cliente", description = "Métodos referentes al cliente.")
public class ClienteController {

    private final LocalService localService;
    private final ClienteService clienteService;

    public ClienteController(LocalService localService, ClienteService clienteService) {
        this.localService = localService;
        this.clienteService = clienteService;
    }

    @GetMapping("/locales")
    @Operation(summary = "Obtener locales", description = "Retorna los locales filtrados según criterios del cliente autenticado")
    @AutorizadoPara(Rol.CLIENTE)
    public ResponseEntity<Page<SimpleLocalDTO>> getLocalesForCliente(
            @AuthenticationPrincipal String email,
            @RequestParam(required = false, defaultValue = "") String nombre,
            @RequestParam(required = false) List<Long> categorias,
            @RequestParam(defaultValue = "RECOMENDADOS") LocalOrdenamiento ordenamiento,
            @RequestParam(defaultValue = "false") boolean soloDisponibles,
            @RequestParam(defaultValue = "true") boolean dentroDeAlcance,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        FilterSimpleLocalDTO filtro = new FilterSimpleLocalDTO();
        filtro.setNombre(nombre);
        filtro.setIdCategorias(categorias);
        filtro.setOrdenamiento(ordenamiento);
        filtro.setSoloDisponibles(soloDisponibles);
        filtro.setDentroDeAlcance(dentroDeAlcance);

        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(localService.getLocalesForCliente(email, filtro, pageable));
    }

    @PostMapping("/eliminar-cuenta")
    @Operation(summary = "Eliminar cuenta cliente.", description = "Eliminado lógico de la cuenta del cliente. cambia su estado a bloqueado.")
    @AutorizadoPara(Rol.CLIENTE)
    public void eliminarCuenta(@AuthenticationPrincipal String emailCliente){
         clienteService.eliminarCuenta(emailCliente);
    }

    @GetMapping("/local")
    @Operation(summary = "Obtiene local por id", description = "Retorna local habilitado")
    @AutorizadoPara(Rol.CLIENTE)
    public ResponseEntity<SimpleLocalDTO> getLocalForCliente(
            @AuthenticationPrincipal String email,
            @RequestParam Long idLocal) {

        return ResponseEntity.ok(localService.getLocalForCliente(email, idLocal));
    }

}
