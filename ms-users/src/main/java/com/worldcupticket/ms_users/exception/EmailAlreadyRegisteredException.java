package com.worldcupticket.ms_users.exception;

public class EmailAlreadyRegisteredException extends RuntimeException {

    public EmailAlreadyRegisteredException() {
        super("Ya existe una cuenta registrada con ese email.");
    }
}
