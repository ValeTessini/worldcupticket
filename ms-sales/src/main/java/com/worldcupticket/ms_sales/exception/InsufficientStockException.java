package com.worldcupticket.ms_sales.exception;

import org.springframework.http.HttpStatus;

public class InsufficientStockException extends ApiException {

    public InsufficientStockException(String sectorId) {
        super(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK", "Not enough tickets available for sector '" + sectorId + "'");
    }
}
