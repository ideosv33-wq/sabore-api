/*
 * DTO de entrada para crear un local
 */
package com.sabore.usuario.local;

import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.sabore.enums.Departamento;
import com.sabore.enums.DisponibilidadLocal;
import com.sabore.enums.MetodoPago;
import com.sabore.usuario.Direccion;
import com.sabore.usuario.DireccionRequest;
import org.springframework.data.jpa.repository.Query;


@JsonPropertyOrder({"id", "nombre", "disponible", "com/sabore/calificacion", "cantCalificaciones", "distanciaKM", "costoEnvio", "rangoKM", "precioKM", "categorias", "direccion", "dentroAlcance"})
    public class SimpleLocalDTO {
        private Long id;
        private String nombre;
        private String fotoPath;
        private Integer rangoKM;
        private Float precioKM;
        private DisponibilidadLocal disponible;
        private Direccion direccion;
        private Double calificacion;
        private Double distanciaKM;
        private Double costoEnvio;
        private List<String> categorias;
        private boolean dentroAlcance;
        private Long cantCalificaciones;
        private Set<MetodoPago> metodosDePago;
        private Double comision;

        public SimpleLocalDTO(Long id, String nombre, Departamento departamento,
                              String localidad, String calle, int numero,
                              Integer apto, Double lat, Double lon, DisponibilidadLocal disponible,
                              Float precioKM, Integer rangoKM, Double comision,
                              String fotoPath, Double calificacion, Long cantCalificaciones) {
        this.id = id;
        this.nombre = nombre;
        this.fotoPath = fotoPath;
        this.rangoKM = rangoKM;
        this.precioKM = precioKM;
        this.disponible = disponible;
        this.direccion = new Direccion(departamento, localidad, calle, numero, apto, lat, lon);
        this.calificacion = calificacion;
        this.comision = comision;
        this.cantCalificaciones = cantCalificaciones;
    }

    public SimpleLocalDTO(Long id, String nombre, String fotoPath,
                          Integer rangoKM, Float precioKM,
                          DisponibilidadLocal estaDisponible,
                          Departamento departamento, String localidad,
                          String calle, int numero, Integer apto,
                          Double calificacion, Long cantCalificaciones, Double distanciaKM,
                          boolean dentroAlcance) {
            this.id = id;
            this.nombre = nombre;
            this.rangoKM = rangoKM;
            this.precioKM = precioKM;
            this.disponible = estaDisponible;
            this.direccion = new Direccion(departamento, localidad, calle, numero, apto);
            this.calificacion = calificacion;
            this.distanciaKM = distanciaKM;
            this.costoEnvio = Math.min(Math.max(distanciaKM, 1.0) * precioKM, 99.0);       //Math.max toma el mas grande de 2 numeros, fija precio minimo posible de envio en 1KM (precioKM).
                                                                                        //Se hardcodea 99 como tope maximo para costo envio (cambiarlo a una variable global o algo d eso)
            this.dentroAlcance = dentroAlcance;
            this.cantCalificaciones = cantCalificaciones;
        }



        public void calcularCostoEnvio(){
            this.costoEnvio = Math.min(Math.max(distanciaKM, 1.0) * precioKM, 99.0);       //Math.max toma el mas grande de 2 numeros, fija precio minimo posible de envio en 1KM (precioKM).
        }
        public void calcularEstaDentroAlcance(){
            this.dentroAlcance = this.rangoKM >= this.distanciaKM;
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

        public Direccion getDireccion() {
            return direccion;
        }

        public void setDireccion(Direccion direccion) {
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

        public DisponibilidadLocal getDisponible() {
            return disponible;
        }

        public Double getCalificacion() {
            return calificacion;
        }

        public void setCalificacion(Double calificacion) {
            this.calificacion = calificacion;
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

    public Long getCantCalificaciones() {
        return cantCalificaciones;
    }

    public void setCantCalificaciones(Long cantCalificaciones) {
        this.cantCalificaciones = cantCalificaciones;
    }

    public String getFotoPath() {
        return fotoPath;
    }

    public void setFotoPath(String fotoPath) {
        this.fotoPath = fotoPath;
    }

    public Set<MetodoPago> getMetodosDePago() {
        return metodosDePago;
    }

    public void setMetodosDePago(Set<MetodoPago> metodosDePago) {
        this.metodosDePago = metodosDePago;
    }
}
