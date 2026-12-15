package com.worldcupticket.ms_sales.exception;

import org.springframework.http.HttpStatus;

/** MercadoPago no responde o el circuit breaker está abierto: conviene reintentar más tarde. */
public class PaymentUnavailableException extends ApiException {

    public PaymentUnavailableException() {
        super(HttpStatus.SERVICE_UNAVAILABLE, "PAYMENT_UNAVAILABLE", "Payment service is temporarily unavailable");
    }
}
