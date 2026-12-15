package com.worldcupticket.ms_catalog.exception;

import org.springframework.http.HttpStatus;

/**
 * Base de los errores de negocio del microservicio.
 *
 * Cada subclase fija el status HTTP y un código estable legible por máquinas
 * (ej. "RESOURCE_NOT_FOUND") que el front puede usar para decidir qué mostrar,
 * sin depender del texto del mensaje.
 *
 * {@link GlobalExceptionHandler} la traduce a una respuesta RFC 9457 (Problem Details).
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    protected ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
