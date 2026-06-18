package com.sabore.calificacion;

import com.sabore.categoria.CategoriaInitializer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Set;
import java.util.stream.Collectors;

public interface CalificacionRepository  extends JpaRepository<Calificacion, Integer> {

    @Query("SELECT count(c) > 0 FROM Calificacion c WHERE c.cliente.email = :email and c.local.id = :idLocal")
    public boolean existeCalificacionALocal(@Param("email") String Email, @Param("idLocal") Long idLocal);

    public Set<Calificacion> findByLocalId(Long id);

}
