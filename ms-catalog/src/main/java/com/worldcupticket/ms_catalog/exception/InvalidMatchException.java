package com.worldcupticket.ms_catalog.exception;

import org.springframework.http.HttpStatus;

/**
 * El pedido de alta/modificación de un partido está bien armado, pero no tiene
 * sentido para el negocio (ej. un equipo contra sí mismo, o un precio para un
 * sector que no es del estadio).
 */
public class InvalidMatchException extends ApiException {

    public InvalidMatchException(String message) {
        super(HttpStatus.BAD_REQUEST, "INVALID_MATCH", message);
    }
}
