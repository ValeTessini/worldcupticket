package com.worldcupticket.ms_catalog.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Boolean (objeto) y no boolean (primitivo) a propósito: con el primitivo, un body
 * vacío ({}) llegaba como false y PAUSABA la venta sin que nadie lo pidiera. Con el
 * objeto, si falta el campo queda null y @NotNull lo rechaza con 400.
 */
public record SalesStatusDTO(
    @NotNull
    Boolean enabled
) {}
