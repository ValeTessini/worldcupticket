package com.worldcupticket.ms_sales.exception;

import org.springframework.http.HttpStatus;

/** Falló la generación del QR de una entrada. Envuelve el error de origen (ZXing o el JSON del payload). */
public class QrGenerationException extends ApiException {

    public QrGenerationException(Throwable cause) {
        super(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "QR_GENERATION_FAILED",
            "An error occurred while generating the ticket QR code",
            cause
        );
    }
}
