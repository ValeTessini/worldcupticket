package com.worldcupticket.ms_sales.exception;

import org.springframework.http.HttpStatus;

/** La entrada existe pero su orden todavía no fue pagada (o fue cancelada). */
public class TicketNotAvailableException extends ApiException {

    public TicketNotAvailableException(String ticketId) {
        super(HttpStatus.CONFLICT, "TICKET_NOT_AVAILABLE", "Ticket " + ticketId + " is not available yet");
    }
}
