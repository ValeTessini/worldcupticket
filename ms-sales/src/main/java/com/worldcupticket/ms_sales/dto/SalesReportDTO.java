package com.worldcupticket.ms_sales.dto;

import java.math.BigDecimal;
import java.util.List;

public record SalesReportDTO(
    long completedOrders,
    long ticketsSold,
    BigDecimal totalRevenue,
    List<SalesSectorReportDTO> bySector
) {}
