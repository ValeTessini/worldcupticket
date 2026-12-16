package com.worldcupticket.ms_catalog.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.worldcupticket.ms_catalog.enums.MatchStage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/**
 * Alta o modificación de un partido desde el panel de admin.
 *
 * Acá solo se valida la FORMA del pedido. Las reglas que necesitan consultar
 * datos (que el estadio y los equipos existan, que cada sector sea del estadio)
 * están en MatchServiceImpl.validateRequest.
 */
public record MatchRequestDTO(
    @NotBlank
    String stadiumId,

    // Sin precios el partido no se puede vender. @Valid valida además cada sector de la lista.
    @NotEmpty @Valid
    List<MatchSectorDTO> sectorsPrice,

    @NotBlank
    String localTeamId,

    @NotBlank
    String awayTeamId,

    @NotNull
    LocalDateTime date,

    @NotNull
    MatchStage stage,

    // Opcional: si no viene, el partido queda con la venta habilitada.
    Boolean salesEnabled
) {}
