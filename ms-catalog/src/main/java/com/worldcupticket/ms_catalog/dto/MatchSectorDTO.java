package com.worldcupticket.ms_catalog.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record MatchSectorDTO(
    @NotBlank
    String sectorId,

    // Positivo, no "mayor o igual a 0": MercadoPago no acepta ítems con precio 0.
    @NotNull @Positive
    BigDecimal price
) {}
