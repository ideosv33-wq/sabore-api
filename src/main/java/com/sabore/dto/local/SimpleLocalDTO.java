/*
 * DTO de entrada para crear un local
 */
package com.sabore.dto.local;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.sabore.dto.cliente.DireccionRequest;
import com.sabore.model.Direccion;
import com.sabore.model.enums.Departamento;
import com.sabore.model.enums.DisponibilidadLocal;
import com.sabore.model.enums.MetodoPago;
import com.sabore.validation.ListaMetodosPago;
import com.sabore.validation.PasswordSegura;
import com.sabore.validation.RutDoceDigitos;
import com.sabore.validation.SoloDigitos;
import com.sabore.validation.TextoAlfanumerico;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;

@JsonPropertyOrder({"id", "nombre", "disponible", "calificacion", "distanciaKM", "costoEnvio", "rangoKM", "precioKM", "categorias", "direccion"})
    public class SimpleLocalDTO {
        private Long id;
        private String nombre;
        private Integer rangoKM;
        private Float precioKM;
        //private List<MetodoPago> metodosDePago;
        private DisponibilidadLocal disponible;
        private DireccionRequest direccion;
        private Double calificacion;
        private Double distanciaKM;
        private Double costoEnvio;
        private List<String> categorias;
        private boolean dentroAlcance;

        public SimpleLocalDTO(Long id, String nombre,
                              Integer rangoKM, Float precioKM,
                              DisponibilidadLocal estaDisponible,
                              Departamento departamento, String localidad,
                              String calle, int numero, Integer apto,
                              Double calificacion, Double distanciaKM, boolean dentroAlcance) {
            this.id = id;
            this.nombre = nombre;
            this.rangoKM = rangoKM;
            this.precioKM = precioKM;
            this.disponible = estaDisponible;
            this.direccion = new DireccionRequest(departamento, localidad, calle, numero, apto);
            this.calificacion = calificacion;
            this.distanciaKM = distanciaKM;
            this.costoEnvio = Math.min(Math.max(distanciaKM, 1.0) * precioKM, 99.0);       //Math.max toma el mas grande de 2 numeros, fija precio minimo posible de envio en 1KM (precioKM).
                                                                                        //Se hardcodea 99 como tope maximo para costo envio (cambiarlo a una variable global o algo d eso)
            this.dentroAlcance = dentroAlcance;
        }
        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getNombre() {
            return nombre;
        }

        public void setNombre(String nombre) {
            this.nombre = nombre;
        }

        public DireccionRequest getDireccion() {
            return direccion;
        }

        public void setDireccion(DireccionRequest direccion) {
            this.direccion = direccion;
        }

        public Integer getRangoKM() {
            return rangoKM;
        }

        public void setRangoKM(Integer rangoKM) {
            this.rangoKM = rangoKM;
        }

        public Float getPrecioKM() {
            return precioKM;
        }

        public Double getCostoEnvio() {
            return costoEnvio;
        }

        public void setCostoEnvio(Double costoEnvio) {
            this.costoEnvio = costoEnvio;
        }

        public void setPrecioKM(Float precioKM) {
            this.precioKM = precioKM;
        }

        public DisponibilidadLocal isDisponible() {
            return disponible;
        }

        public void setDisponible(DisponibilidadLocal disponible) {
            this.disponible = disponible;
        }

        public Double getCalificacion() {
            return calificacion;
        }

        public void setCalificacion(Double calificacion) {
            this.calificacion = calificacion;
        }

        public DisponibilidadLocal getDisponible() {
            return disponible;
        }

        public Double getDistanciaKM() {
            return distanciaKM;
        }

        public void setDistanciaKM(Double distanciaKM) {
            this.distanciaKM = distanciaKM;
        }

        public List<String> getCategorias() {
            return categorias;
        }

        public void setCategorias(List<String> categorias) {
            this.categorias = categorias;
        }

    public boolean isDentroAlcance() {
        return dentroAlcance;
    }

    public void setDentroAlcance(boolean dentroAlcance) {
        this.dentroAlcance = dentroAlcance;
    }
}
