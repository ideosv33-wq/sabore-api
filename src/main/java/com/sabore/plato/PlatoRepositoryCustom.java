package com.sabore.plato;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface PlatoRepositoryCustom {
    Page<PlatoResponse> getPlatosFiltro(FilterPlatoClienteDTO filtro, List<Long> localIds, Pageable pageable);
}