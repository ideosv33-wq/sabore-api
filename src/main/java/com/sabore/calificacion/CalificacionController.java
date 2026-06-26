package com.sabore.calificacion;

import com.sabore.config.openapi.AutorizadoPara;
import com.sabore.enums.CalificacionOrdenamiento;
import com.sabore.enums.Rol;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/calificacion")
@Tag(name = "Calificacion", description = "Alta, modificación y baja de calificaciones")
public class CalificacionController {

    private final CalificacionService calificacionService;

    public CalificacionController(CalificacionService calificacionService) {
        this.calificacionService = calificacionService;
    }

    /**
     * Endpoints de locales: CALIFICAR LOCAL, MODIFICAR CALIFICACION A LOCAL, ELIMINAR CALIFICACION A LOCAL.
     * **/

    @PostMapping("/local/{idLocal}")
    @Operation(summary = "Calificar un Local", description = "Crea una calificación Cliente ---> Local")
    @AutorizadoPara(Rol.CLIENTE)
    public ResponseEntity<CalificacionResponse> calificarLocal(
            @AuthenticationPrincipal String email,
            @PathVariable Long idLocal,
            @io.swagger.v3.oas.annotations.Parameter(
                    content = @io.swagger.v3.oas.annotations.media.Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @io.swagger.v3.oas.annotations.media.Schema(
                                    implementation = NewCalificacionDTO.class
                            )
                    )
            )
            @Valid
            @RequestBody NewCalificacionDTO request) {
        return ResponseEntity.ok(calificacionService.calificarLocal(request, email, idLocal));
    }

    @PutMapping("/local/{idCalificacion}")
    @Operation(summary = "Modificar calificacion a un Local", description = "Modifica una calificación Cliente ---> Local")
    @AutorizadoPara(Rol.CLIENTE)
    public ResponseEntity<CalificacionResponse> modificarCalificacionLocal(
            @AuthenticationPrincipal String email,
            @PathVariable Integer idCalificacion,
            @io.swagger.v3.oas.annotations.Parameter(
                    content = @io.swagger.v3.oas.annotations.media.Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @io.swagger.v3.oas.annotations.media.Schema(
                                    implementation = UpdateCalificacionDTO.class
                            )
                    )
            )
            @Valid
            @RequestBody UpdateCalificacionDTO request) {

        return ResponseEntity.ok(calificacionService.modificarCalificacion(request, email, idCalificacion));
    }

    @DeleteMapping("/local/{idCalificacion}")
    @Operation(summary = "Eliminar calificacion a un Local", description = "Elimina una calificación Cliente ---> Local")
    @AutorizadoPara(Rol.CLIENTE)
    public ResponseEntity<Void> eliminarCalificacionLocal(
            @AuthenticationPrincipal String email,
            @PathVariable Integer idCalificacion) {
        calificacionService.eliminarCalificacion(email, idCalificacion);
        return ResponseEntity.noContent().build();
    }

    /**
     * Endpoints de locales: CALIFICAR CLIENTE, MODIFICAR CALIFICACION A CLIENTE, ELIMINAR CALIFICACION A CLIENTE
     * **/

    @PostMapping("/cliente/{idCliente}")
    @Operation(summary = "Calificar un Cliente", description = "Crea una calificación Local ---> Cliente")
    @AutorizadoPara(Rol.LOCAL)
    public ResponseEntity<CalificacionResponse> calificarCliente(
            @AuthenticationPrincipal String email,
            @PathVariable Long idCliente,
            @io.swagger.v3.oas.annotations.Parameter(
                    content = @io.swagger.v3.oas.annotations.media.Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @io.swagger.v3.oas.annotations.media.Schema(
                                    implementation = NewCalificacionDTO.class
                            )
                    )
            )
            @Valid
            @RequestBody NewCalificacionDTO request) {
        return ResponseEntity.ok(calificacionService.calificarCliente(request, email, idCliente));
    }

    @PutMapping("/cliente/{idCalificacion}")
    @Operation(summary = "Modificar calificacion a un Cliente", description = "Modifica una calificación Local ---> Cliente")
    @AutorizadoPara(Rol.LOCAL)
    public ResponseEntity<CalificacionResponse> modificarCalificacionCliente(
            @AuthenticationPrincipal String email,
            @PathVariable Integer idCalificacion,
            @io.swagger.v3.oas.annotations.Parameter(
                    content = @io.swagger.v3.oas.annotations.media.Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @io.swagger.v3.oas.annotations.media.Schema(
                                    implementation = UpdateCalificacionDTO.class
                            )
                    )
            )
            @Valid
            @RequestBody UpdateCalificacionDTO request) {

        return ResponseEntity.ok(calificacionService.modificarCalificacion(request, email, idCalificacion));
    }

    @DeleteMapping("/cliente/{idCalificacion}")
    @Operation(summary = "Eliminar calificacion a un Cliente", description = "Elimina una calificación de Local ---> Cliente")
    @AutorizadoPara(Rol.LOCAL)
    public ResponseEntity<Void> eliminarCalificacionCliente(
            @AuthenticationPrincipal String email,
            @PathVariable Integer idCalificacion) {
        calificacionService.eliminarCalificacion(email, idCalificacion);
        return ResponseEntity.noContent().build();
    }

    /**
     * Endpoints públicos, reutilizables en cliente y local. LISTAR CALIFICACIONES CLIENTE/LOCAL, OBTENER CALIFICACION CLIENTE/LOCAL
     * **/

    @GetMapping("/local/{idLocal}/calificaciones")
    @Operation(summary = "Listar calificaciones a un Local", description = "Lista todas las calificaciones Cliente ---> Local")
    public ResponseEntity<List<CalificacionLocalDTO>> listarCalificacionesALocal(
            @PathVariable Long idLocal,
            @RequestParam (required = false) CalificacionOrdenamiento sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(calificacionService.listarCalificacionesALocal(idLocal, sort, page, size));
    }

    @GetMapping("/local/global")
    @Operation(
            summary = "Calificación global del local autenticado",
            description = "Promedio (1 a 5, con 1 decimal) de las calificaciones recibidas por el local autenticado.")
    @AutorizadoPara(Rol.LOCAL)
    public ResponseEntity<CalificacionGlobalResponse> obtenerCalificacionGlobalLocal(
            @AuthenticationPrincipal String email) {
        return ResponseEntity.ok(calificacionService.obtenerCalificacionGlobalLocal(email));
    }

    @GetMapping("/cliente/global")
    @Operation(
            summary = "Calificación global del cliente autenticado",
            description = "Promedio (1 a 5, con 1 decimal) de las calificaciones recibidas por el cliente autenticado.")
    @AutorizadoPara(Rol.CLIENTE)
    public ResponseEntity<CalificacionGlobalResponse> obtenerCalificacionGlobalCliente(
            @AuthenticationPrincipal String email) {
        return ResponseEntity.ok(calificacionService.obtenerCalificacionGlobalCliente(email));
    }

    @GetMapping("/cliente/{idCliente}/calificaciones")
    @Operation(summary = "Listar calificaciones a un Cliente", description = "Lista todas las calificaciones de Local ---> Cliente")
    public ResponseEntity<List<CalificacionLocalDTO>> listarCalificacionesACliente(
            @PathVariable Long idCliente,
            @RequestParam (required = false) CalificacionOrdenamiento sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(calificacionService.listarCalificacionesACliente(idCliente, sort, page, size));
    }

    @GetMapping("/{idCalificacion}/local")
    @Operation(summary = "Obtiene una calificacion a un Local", description = "Devuelve los datos de una calificación Cliente ---> Local")
    public ResponseEntity<CalificacionLocalDTO> obtenerCalificacionDeLocal(
            @PathVariable Integer idCalificacion) {
        return ResponseEntity.ok(calificacionService.obtenerCalificacion(idCalificacion));
    }

    @GetMapping("/{idCalificacion}/cliente")
    @Operation(summary = "Obtiene una calificacion a un Cliente", description = "Devuelve los datos de una calificación Local ---> Cliente")
    public ResponseEntity<CalificacionLocalDTO> obtenerCalificacionACliente(
            @PathVariable Integer idCalificacion) {
        return ResponseEntity.ok(calificacionService.obtenerCalificacion(idCalificacion));
    }


}
