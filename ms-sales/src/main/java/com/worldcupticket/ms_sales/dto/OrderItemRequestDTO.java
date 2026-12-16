package com.worldcupticket.ms_sales.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record OrderItemRequestDTO(
    @NotBlank
    String matchId,

    @NotBlank
    String sectorId,

    // Si el campo no viene, el int queda en 0 y @Positive lo rechaza igual.
    @Positive
    int quantity
) {}
