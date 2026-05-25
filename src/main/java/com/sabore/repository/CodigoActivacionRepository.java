package com.sabore.repository;

import com.sabore.model.CodigoVerificacion;
import com.sabore.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CodigoActivacionRepository extends JpaRepository<CodigoVerificacion, String> {
    Optional<CodigoVerificacion> findByUsuario(Usuario usuario);

}
