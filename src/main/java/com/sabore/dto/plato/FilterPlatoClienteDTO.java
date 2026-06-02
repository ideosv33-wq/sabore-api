package com.sabore.dto.plato;


import io.swagger.v3.oas.annotations.media.Schema;


@Schema(description = "Filtro para ordenar platos")
public record FilterPlatoClienteDTO (
        @Schema(example = "100") Integer minPrecio,
        @Schema(example = "200") Integer maxCosto,
        @Schema(example = "Carnes") String categoria,
        @Schema(example = "McDonalds") String nombre,
        @Schema(example = "ASC o DESC") String ordenPrecio
){}
