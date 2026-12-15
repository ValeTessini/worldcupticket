package com.worldcupticket.ms_sales.exception;

import org.springframework.http.HttpStatus;

public class EmptyCartException extends ApiException {

    public EmptyCartException() {
        super(HttpStatus.BAD_REQUEST, "EMPTY_CART", "The order must contain at least one item");
    }
}
