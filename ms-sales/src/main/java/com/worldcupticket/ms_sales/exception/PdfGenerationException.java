package com.worldcupticket.ms_sales.exception;

import org.springframework.http.HttpStatus;

/** Falló la generación del PDF de una entrada. */
public class PdfGenerationException extends ApiException {

    public PdfGenerationException(Throwable cause) {
        super(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "PDF_GENERATION_FAILED",
            "An error occurred while generating the ticket PDF",
            cause
        );
    }
}
