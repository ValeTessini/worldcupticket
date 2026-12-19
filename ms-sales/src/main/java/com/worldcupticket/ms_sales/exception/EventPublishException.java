package com.worldcupticket.ms_sales.exception;

import org.springframework.http.HttpStatus;

/** No se pudo armar o publicar un evento para RabbitMQ (ej. el de orden confirmada). */
public class EventPublishException extends ApiException {

    public EventPublishException(String event, Throwable cause) {
        super(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "EVENT_PUBLISH_FAILED",
            "Could not publish the '" + event + "' event",
            cause
        );
    }
}
