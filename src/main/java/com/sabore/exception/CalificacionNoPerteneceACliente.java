package com.sabore.exception;

public class CalificacionNoPerteneceACliente extends RuntimeException {
    public CalificacionNoPerteneceACliente(String message) {
        super(message);
    }
}
