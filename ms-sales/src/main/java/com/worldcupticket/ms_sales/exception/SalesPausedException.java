package com.worldcupticket.ms_sales.exception;

public class SalesPausedException extends RuntimeException {

    public SalesPausedException() {
        super("Sales are paused for one or more matches");
    }
}
