package com.worldcupticket.ms_sales.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.worldcupticket.ms_sales.dto.SalesReportDTO;
import com.worldcupticket.ms_sales.service.SalesReportService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/sales/admin/reports")
@RequiredArgsConstructor
public class AdminReportController {

    private final SalesReportService salesReportService;

    @GetMapping("/summary")
    public ResponseEntity<SalesReportDTO> getSummary() {
        return ResponseEntity.ok(salesReportService.getSummary());
    }
}
