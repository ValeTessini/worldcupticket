package com.worldcupticket.ms_catalog.dto;

import com.worldcupticket.ms_catalog.enums.SectorType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record StadiumSectorDTO(
    // Opcional: si viene vacío, StadiumServiceImpl lo genera a partir del nombre.
    String id,

    @NotBlank @Size(max = 100)
    String name,

    @Positive
    int capacity,

    @NotNull
    SectorType type
) {}
