package com.worldcupticket.ms_sales.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

public record OrderRequestDTO(
    // @Valid hace que también se validen los campos de cada item de la lista.
    @NotEmpty @Valid
    List<OrderItemRequestDTO> items
    )
{}
