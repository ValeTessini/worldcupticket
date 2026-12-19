package com.worldcupticket.ms_sales.exception;

public class StockUnavailableException extends RuntimeException {

    public StockUnavailableException() {
        super("No hay entradas suficientes para el sector seleccionado. Probá con menos cantidad u otro sector.");
    }

    public StockUnavailableException(String message) {
        super(message);
    }
}
