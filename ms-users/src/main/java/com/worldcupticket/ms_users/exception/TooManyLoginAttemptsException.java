package com.worldcupticket.ms_users.exception;

import org.springframework.http.HttpStatus;

public class TooManyLoginAttemptsException extends ApiException {

    public TooManyLoginAttemptsException() {
        super(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_LOGIN_ATTEMPTS",
                "Demasiados intentos fallidos. Intentá nuevamente en unos minutos.");
    }
}
