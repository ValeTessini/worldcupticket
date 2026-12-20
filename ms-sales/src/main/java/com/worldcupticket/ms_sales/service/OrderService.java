package com.worldcupticket.ms_sales.service;

import java.util.List;

import com.worldcupticket.ms_sales.dto.OrderRequestDTO;
import com.worldcupticket.ms_sales.dto.OrderResponseDTO;
import com.worldcupticket.ms_sales.enums.OrderCompletionOutcome;

public interface OrderService {

    public OrderResponseDTO createOrder(OrderRequestDTO orderRequestDTO, Long userId, String authorization);
    public List<OrderResponseDTO> getOrdersByUserId(Long userId);
    public OrderResponseDTO getOrderByOrderId(Long orderId, Long userId);
    public OrderCompletionOutcome completeOrder(Long orderId);
    public void markRefundPending(Long orderId, Long paymentId);
    public void markRefunded(Long orderId, Long paymentId);
    public void cancelOrder(Long orderId);

}
