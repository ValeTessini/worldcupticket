package com.worldcupticket.ms_catalog.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.worldcupticket.ms_catalog.enums.MatchStage;

public record MatchRequestDTO(
    String stadiumId,
    List<MatchSectorDTO> sectorsPrice,
    String localTeamId,
    String awayTeamId,
    LocalDateTime date,
    MatchStage stage,
    Boolean salesEnabled
) {}
