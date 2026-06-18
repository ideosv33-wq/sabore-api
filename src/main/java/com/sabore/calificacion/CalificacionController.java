package com.sabore.calificacion;

import com.sabore.config.openapi.AutorizadoPara;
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

    @PostMapping("/local/{idLocal}")
    @Operation(summary = "Calificar un Local", description = "Crea una calificación de un Cliente a un Local")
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
    @Operation(summary = "Modificar calificacion a un Local", description = "Modifica una calificación de un Cliente a un Local")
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

        return ResponseEntity.ok(calificacionService.modificarCalificacionLocal(request, email, idCalificacion));
    }

    @DeleteMapping("/local/{idCalificacion}")
    @Operation(summary = "Eliminar calificacion a un Local", description = "Elimina una calificación de Cliente a un Local")
    @AutorizadoPara(Rol.CLIENTE)
    public ResponseEntity<Void> eliminarCalificacionLocal(
            @AuthenticationPrincipal String email,
            @PathVariable Integer idCalificacion) {
        calificacionService.eliminarCalificacionLocal(email, idCalificacion);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/local/{idLocal}/calificaciones")
    @Operation(summary = "Listar calificaciones a un Local", description = "Lista todas las calificaciones de Clientes a un Local")
    public ResponseEntity<List<CalificacionLocalDTO>> listarCalificacionesDeLocal(
            @PathVariable Long idLocal) {

        return ResponseEntity.ok(calificacionService.listarCalificacionesDeLocal(idLocal));
    }

    @GetMapping("/{idCalificacion}/local")
    @Operation(summary = "Obtiene una calificacion a un Local", description = "Devuelve los datos de una calificación de Cliente a un Local")
    public ResponseEntity<CalificacionLocalDTO> obtenerCalificacionDeLocal(
            @PathVariable Integer idCalificacion) {
        return ResponseEntity.ok(calificacionService.obtenerCalificacion(idCalificacion));
    }



}
