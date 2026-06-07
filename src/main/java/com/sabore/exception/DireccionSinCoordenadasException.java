/*
 * Se lanza cuando una Dirección no tiene lat/lon geocodificados y se
 * intenta calcular una distancia a partir de sus coordenadas.
 */
package com.sabore.exception;

public class DireccionSinCoordenadasException extends RuntimeException {
    public DireccionSinCoordenadasException(String message) {
        super(message);
    }
}
