package com.worldcupticket.ms_users.exception;

import org.springframework.http.HttpStatus;

public class TooManyLoginAttemptsException extends ApiException {

    private final long retryAfterSeconds;

    public TooManyLoginAttemptsException(long retryAfterSeconds) {
        super(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_LOGIN_ATTEMPTS",
                "Demasiados intentos fallidos. El acceso quedó bloqueado temporalmente; intentá nuevamente en "
                        + retryAfterSeconds + " segundos.");
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
