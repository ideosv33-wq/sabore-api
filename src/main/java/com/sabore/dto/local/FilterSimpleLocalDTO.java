package com.sabore.dto.local;

import com.sabore.model.enums.DisponibilidadLocal;
import com.sabore.model.enums.LocalOrdenamiento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public class FilterSimpleLocalDTO {

    @Size(max = 20, message = "El nombre no puede superar los 20 caracteres")
    private String nombre = "";

    @Valid
    private List<@Positive(message = "El id de categoría debe ser positivo") Long> idCategorias;

    private LocalOrdenamiento ordenamiento = LocalOrdenamiento.RECOMENDADOS;

    private boolean soloDisponibles = false;
    private boolean dentroDeAlcance = false;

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