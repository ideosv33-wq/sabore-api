package com.sabore.repository;

import com.sabore.dto.local.FilterSimpleLocalDTO;
import com.sabore.dto.local.SimpleLocalDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface LocalRepositoryCustom {
    Page<SimpleLocalDTO> getLocalesFiltro(FilterSimpleLocalDTO filtro, Double lat, Double lon, Double umbral, Double avgPromedios, Pageable pageable);
}