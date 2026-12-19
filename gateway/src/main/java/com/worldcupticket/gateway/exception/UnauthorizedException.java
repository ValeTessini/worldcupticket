package com.worldcupticket.gateway.exception;

/** Request a una ruta protegida sin token, o con un token inválido/vencido. */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
