package com.worldcupticket.ms_sales.exception;

import org.springframework.http.HttpStatus;

/** El admin pausó la venta de alguno de los partidos del carrito. */
public class SalesPausedException extends ApiException {

    public SalesPausedException() {
        super(HttpStatus.CONFLICT, "SALES_PAUSED", "Sales are paused for one or more matches");
    }
}
