package com.worldcupticket.ms_users.exception;

import org.springframework.http.HttpStatus;

/**
 * Login fallido. Se usa el MISMO mensaje para "email inexistente" y "contraseña
 * incorrecta": si fueran distintos, un atacante podría averiguar qué emails están
 * registrados (user enumeration).
 */
public class InvalidCredentialsException extends ApiException {

    public InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password");
    }
}
