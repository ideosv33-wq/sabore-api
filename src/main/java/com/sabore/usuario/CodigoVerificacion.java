package com.sabore.usuario;

import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import java.security.SecureRandom;
import java.time.LocalDateTime;

import jakarta.persistence.Entity;

@Entity
public class CodigoVerificacion {

    @Id
    String token;
    LocalDateTime expiracion;

    @ManyToOne
    Usuario usuario;

    public CodigoVerificacion(){
        this.token = String.format("%06d", new SecureRandom().nextInt(999999));
        this.expiracion = LocalDateTime.now().plusMinutes(15);
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public String getCodigo(){
        return token;
    }

    public Usuario getUsuario() {
        return usuario;
    }


    public boolean estaExpirado(){
        return (LocalDateTime.now().isAfter(expiracion));
    }

}
