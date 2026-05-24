package com.sabore.repository;

import com.sabore.model.CodigoActivacion;
import com.sabore.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CodigoActivacionRepository extends JpaRepository<CodigoActivacion, String> {
    Optional<CodigoActivacion> findByUsuario(Usuario usuario);

}
