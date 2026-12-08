package com.worldcupticket.ms_sales.exception;

public class MaxTicketsExceededException extends RuntimeException {

    public MaxTicketsExceededException() {
        super("Maximum of 6 tickets per order");
    }
}
