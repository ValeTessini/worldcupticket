package com.worldcupticket.ms_sales.dto;

import java.math.BigDecimal;

public record SalesSectorReportDTO(
    String matchId,
    String sectorId,
    long quantity,
    BigDecimal revenue
) {}
