package com.worldcupticket.ms_users.exception;

public class TooManyLoginAttemptsException extends RuntimeException {

    public TooManyLoginAttemptsException() {
        super("Demasiados intentos fallidos. Intentá nuevamente en unos minutos.");
    }
}
