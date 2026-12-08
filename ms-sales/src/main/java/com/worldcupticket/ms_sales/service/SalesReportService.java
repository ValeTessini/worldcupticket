package com.worldcupticket.ms_sales.service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.worldcupticket.ms_sales.domain.Order;
import com.worldcupticket.ms_sales.domain.OrderItem;
import com.worldcupticket.ms_sales.dto.SalesReportDTO;
import com.worldcupticket.ms_sales.dto.SalesSectorReportDTO;
import com.worldcupticket.ms_sales.enums.Status;
import com.worldcupticket.ms_sales.repository.OrderRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SalesReportService {

    private final OrderRepository orderRepository;

    @Transactional(readOnly = true)
    public SalesReportDTO getSummary() {
        List<Order> orders = orderRepository.findByStatus(Status.COMPLETED);
        Map<String, SalesSectorReportDTO> bySector = new LinkedHashMap<>();
        long ticketsSold = 0;
        BigDecimal totalRevenue = BigDecimal.ZERO;

        for (Order order : orders) {
            for (OrderItem item : order.getItems()) {
                long quantity = item.getQuantity();
                BigDecimal revenue = item.getUnitPrice().multiply(BigDecimal.valueOf(quantity));
                ticketsSold += quantity;
                totalRevenue = totalRevenue.add(revenue);

                String key = item.getMatchId() + "|" + item.getSectorId();
                SalesSectorReportDTO current = bySector.get(key);
                if (current == null) {
                    bySector.put(key, new SalesSectorReportDTO(item.getMatchId(), item.getSectorId(),
                            quantity, revenue));
                } else {
                    bySector.put(key, new SalesSectorReportDTO(current.matchId(), current.sectorId(),
                            current.quantity() + quantity, current.revenue().add(revenue)));
                }
            }
        }

        return new SalesReportDTO(orders.size(), ticketsSold, totalRevenue, List.copyOf(bySector.values()));
    }
}
