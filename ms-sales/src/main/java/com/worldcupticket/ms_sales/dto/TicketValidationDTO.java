package com.worldcupticket.ms_sales.dto;

public record TicketValidationDTO(
    boolean valid,
    String message,
    TicketResponseDTO ticket
) {}
