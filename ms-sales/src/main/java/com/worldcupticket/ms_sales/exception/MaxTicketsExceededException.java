package com.worldcupticket.ms_sales.exception;

import org.springframework.http.HttpStatus;

/** La orden supera el máximo de entradas permitido por operación. */
public class MaxTicketsExceededException extends ApiException {

    public MaxTicketsExceededException() {
        super(HttpStatus.CONFLICT, "MAX_TICKETS_EXCEEDED", "Maximum of 6 tickets per order");
    }
}
