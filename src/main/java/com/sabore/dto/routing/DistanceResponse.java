package com.sabore.dto.routing;

public class DistanceResponse {

    private String origenDireccion;
    private String destinoDireccion;
    private double origenLat;
    private double origenLon;
    private double destinoLat;
    private double destinoLon;
    private double distanciaKm;
    private int    tiempoSegundos;
    private String tiempoFormateado;
    private int    demoraTraficoSegundos;

    public DistanceResponse(String origenDireccion, String destinoDireccion, double origenLat, double origenLon, double destinoLat, double destinoLon,double distanciaKm, int tiempoSegundos, String tiempoFormateado, int demoraTraficoSegundos) {
        this.origenDireccion = origenDireccion;
        this.destinoDireccion = destinoDireccion;
        this.origenLat = origenLat;
        this.origenLon = origenLon;
        this.destinoLat = destinoLat;
        this.destinoLon = destinoLon;
        this.distanciaKm = distanciaKm;
        this.tiempoSegundos = tiempoSegundos;
        this.tiempoFormateado = tiempoFormateado;
        this.demoraTraficoSegundos = demoraTraficoSegundos;
    }

    public String getOrigenDireccion() {
        return origenDireccion;
    }

    public void setOrigenDireccion(String origenDireccion) {
        this.origenDireccion = origenDireccion;
    }

    public String getDestinoDireccion() {
        return destinoDireccion;
    }

    public void setDestinoDireccion(String destinoDireccion) {
        this.destinoDireccion = destinoDireccion;
    }

    public double getOrigenLat() {
        return origenLat;
    }

    public void setOrigenLat(double origenLat) {
        this.origenLat = origenLat;
    }

    public double getDestinoLat() {
        return destinoLat;
    }

    public void setDestinoLat(double destinoLat) {
        this.destinoLat = destinoLat;
    }

    public double getOrigenLon() {
        return origenLon;
    }

    public void setOrigenLon(double origenLon) {
        this.origenLon = origenLon;
    }

    public double getDestinoLon() {
        return destinoLon;
    }

    public void setDestinoLon(double destinoLon) {
        this.destinoLon = destinoLon;
    }

    public double getDistanciaKm() {
        return distanciaKm;
    }

    public void setDistanciaKm(double distanciaKm) {
        this.distanciaKm = distanciaKm;
    }

    public int getTiempoSegundos() {
        return tiempoSegundos;
    }

    public void setTiempoSegundos(int tiempoSegundos) {
        this.tiempoSegundos = tiempoSegundos;
    }

    public String getTiempoFormateado() {
        return tiempoFormateado;
    }

    public void setTiempoFormateado(String tiempoFormateado) {
        this.tiempoFormateado = tiempoFormateado;
    }

    public int getDemoraTraficoSegundos() {
        return demoraTraficoSegundos;
    }

    public void setDemoraTraficoSegundos(int demoraTraficoSegundos) {
        this.demoraTraficoSegundos = demoraTraficoSegundos;
    }
}