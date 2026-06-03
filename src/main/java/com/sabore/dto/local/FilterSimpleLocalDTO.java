package com.sabore.dto.local;

import com.sabore.model.enums.DisponibilidadLocal;
import com.sabore.model.enums.LocalOrdenamiento;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "Filtro para búsqueda de locales")
public class FilterSimpleLocalDTO {

    @Schema(description = "Nombre del local o plato a buscar", example = "pizza")
    private String nombre = "";

    @Schema(description = "IDs de categorías a filtrar")
    private List<@Positive Long> idCategorias;

    @Schema(description = "Criterio de ordenamiento", example = "RECOMENDADOS")
    private LocalOrdenamiento ordenamiento = LocalOrdenamiento.RECOMENDADOS;

    @Schema(description = "Solo mostrar locales disponibles", example = "false")
    private boolean soloDisponibles = false;

    @Schema(description = "Solo mostrar locales dentro de su rango de entrega", example = "true")
    private boolean dentroDeAlcance = true;


    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre != null ? nombre : ""; }

    public LocalOrdenamiento getOrdenamiento() { return ordenamiento; }
    public void setOrdenamiento(LocalOrdenamiento ordenamiento) {
        this.ordenamiento = ordenamiento != null ? ordenamiento : LocalOrdenamiento.RECOMENDADOS;
    }

    public List<Long> getIdCategorias() { return idCategorias; }
    public void setIdCategorias(List<Long> idCategorias) { this.idCategorias = idCategorias; }

    public boolean isSoloDisponibles() { return soloDisponibles; }
    public void setSoloDisponibles(boolean soloDisponibles) { this.soloDisponibles = soloDisponibles; }

    public boolean isDentroDeAlcance() {
        return dentroDeAlcance;
    }

    public void setDentroDeAlcance(boolean dentroDeAlcance) {
        this.dentroDeAlcance = dentroDeAlcance;
    }
}