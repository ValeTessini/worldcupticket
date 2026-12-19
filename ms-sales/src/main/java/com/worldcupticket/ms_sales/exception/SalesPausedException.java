package com.worldcupticket.ms_sales.exception;

public class SalesPausedException extends RuntimeException {

    public SalesPausedException() {
        super("Las ventas para uno o más partidos están pausadas. Probá con otro partido o intentá más tarde.");
    }
}
