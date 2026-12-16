package com.worldcupticket.ms_sales.messaging;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.worldcupticket.ms_sales.exception.EventPublishException;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OrderEventPublisher {

    private static final String ORDER_CONFIRMED_EXCHANGE = "order.confirmed.exchange";
    private static final String ORDER_CONFIRMED_ROUTING_KEY = "order.confirmed";

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public void publishOrderConfirmed(Long orderId, String email, String customerName, String ticketUrl,
            List<String> ticketIds) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("orderId", orderId.toString());
        event.put("email", email);
        event.put("customerName", customerName);
        event.put("ticketUrl", ticketUrl);
        event.put("tickets", ticketIds == null ? List.of() : ticketIds);

        try {
            rabbitTemplate.convertAndSend(ORDER_CONFIRMED_EXCHANGE, ORDER_CONFIRMED_ROUTING_KEY,
                    objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException ex) {
            throw new EventPublishException(ORDER_CONFIRMED_ROUTING_KEY, ex);
        }
    }
}
