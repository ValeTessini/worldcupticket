package com.worldcupticket.ms_sales.messaging;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.worldcupticket.ms_sales.config.MatchEventsConfig;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OrderChangedPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public void publish(String email, String subject, String body) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("email", email);
        event.put("subject", subject);
        event.put("body", body);
        try {
            rabbitTemplate.convertAndSend(
                MatchEventsConfig.ORDER_CHANGED_EXCHANGE,
                MatchEventsConfig.ORDER_CHANGED_ROUTING_KEY,
                objectMapper.writeValueAsString(event));
        } catch (Exception ex) {
            System.err.println("[ms-sales] No se pudo publicar notificación de cambio: " + ex.getMessage());
        }
    }
}
