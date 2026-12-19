package com.worldcupticket.ms_sales.exception;

public class SectorUnavailableException extends RuntimeException {

    public SectorUnavailableException() {
        super("El sector seleccionado ya no está disponible para este partido.");
    }
}
