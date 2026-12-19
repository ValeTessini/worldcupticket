package com.worldcupticket.ms_sales.exception;

import org.springframework.http.HttpStatus;

/** El sector elegido ya no existe en el estadio (ej. el admin lo eliminó después de agregarlo al carrito). */
public class SectorUnavailableException extends ApiException {

    public SectorUnavailableException() {
        super(HttpStatus.CONFLICT, "SECTOR_UNAVAILABLE",
                "El sector seleccionado ya no está disponible para este partido.");
    }
}
