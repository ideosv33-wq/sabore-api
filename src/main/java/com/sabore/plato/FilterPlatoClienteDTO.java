package com.sabore.plato;

import com.sabore.enums.PlatoOrdenamiento;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;

import java.util.List;

@Schema(description = "Filtro para búsqueda de platos")
public class FilterPlatoClienteDTO {

    @Schema(description = "Nombre del plato a buscar", example = "milanesa")
    private String nombre = "";

    @Schema(description = "IDs de categorías a filtrar")
    private List<@Positive Long> idCategorias;

    @Schema(description = "Precio mínimo", example = "100")
    private Float minPrecio;

    @Schema(description = "Precio máximo", example = "500")
    private Float maxPrecio;

    @Schema(description = "Criterio de ordenamiento", example = "PRECIO_ASC")
    private PlatoOrdenamiento ordenamiento = PlatoOrdenamiento.NOMBRE_ASC;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre != null ? nombre : ""; }

    public List<Long> getIdCategorias() { return idCategorias; }
    public void setIdCategorias(List<Long> idCategorias) { this.idCategorias = idCategorias; }

    public Float getMinPrecio() { return minPrecio; }
    public void setMinPrecio(Float minPrecio) { this.minPrecio = minPrecio; }

    public Float getMaxPrecio() { return maxPrecio; }
    public void setMaxPrecio(Float maxPrecio) { this.maxPrecio = maxPrecio; }

    public PlatoOrdenamiento getOrdenamiento() { return ordenamiento; }
    public void setOrdenamiento(PlatoOrdenamiento ordenamiento) {
        this.ordenamiento = ordenamiento != null ? ordenamiento : PlatoOrdenamiento.NOMBRE_ASC;
    }
}