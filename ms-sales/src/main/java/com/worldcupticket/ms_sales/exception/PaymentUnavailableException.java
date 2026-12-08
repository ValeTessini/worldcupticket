package com.worldcupticket.ms_sales.exception;

public class PaymentUnavailableException extends RuntimeException {

    public PaymentUnavailableException() {
        super("Payment service is temporarily unavailable");
    }
}
