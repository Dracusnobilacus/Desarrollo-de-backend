package com.fube.pedidos.excepciones;

import org.springframework.http.HttpStatus;

public class ServicioExternoException extends RuntimeException {

    private final HttpStatus status;

    public ServicioExternoException(String mensaje, HttpStatus status, Throwable causa) {
        super(mensaje, causa);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
