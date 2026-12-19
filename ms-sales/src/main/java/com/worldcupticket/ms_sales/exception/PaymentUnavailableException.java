package com.worldcupticket.ms_sales.exception;

public class PaymentUnavailableException extends RuntimeException {

    public PaymentUnavailableException() {
        super("El servicio de pago no está disponible en este momento. Intentá nuevamente en unos segundos.");
    }
}
