package com.worldcupticket.ms_sales.exception;

public class MaxTicketsExceededException extends RuntimeException {

    public MaxTicketsExceededException() {
        super("Solo podés comprar hasta 6 entradas por operación.");
    }
}
