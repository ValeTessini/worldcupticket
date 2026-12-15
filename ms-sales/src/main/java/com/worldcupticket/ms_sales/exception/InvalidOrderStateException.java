package com.worldcupticket.ms_sales.exception;

import org.springframework.http.HttpStatus;

import com.worldcupticket.ms_sales.enums.Status;

/** La operación no es válida para el estado actual de la orden (ej. completar una orden cancelada). */
public class InvalidOrderStateException extends ApiException {

    public InvalidOrderStateException(Long orderId, Status current, Status expected) {
        super(HttpStatus.CONFLICT, "INVALID_ORDER_STATE",
                "Order " + orderId + " is " + current + " but must be " + expected);
    }
}
