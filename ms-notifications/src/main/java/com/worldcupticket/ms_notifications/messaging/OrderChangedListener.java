package com.worldcupticket.ms_notifications.messaging;

import java.util.Map;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.worldcupticket.ms_notifications.service.NotificationService;

@Component
public class OrderChangedListener {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public OrderChangedListener(NotificationService notificationService) {
        this.notificationService = notificationService;
        this.objectMapper = new ObjectMapper();
    }

    @RabbitListener(queues = "order.changed.queue")
    public void onOrderChanged(String payload) {
        try {
            JsonNode event = objectMapper.readTree(payload);
            String email = event.path("email").asText("");
            String subject = event.path("subject").asText("Cambios en tu compra");
            String body = event.path("body").asText("");
            if (email.isBlank()) {
                return;
            }
            notificationService.sendMail(email, subject, body, Map.of());
        } catch (Exception ex) {
            System.err.println("[ms-notifications] Error procesando cambio de partido: " + ex.getMessage());
        }
    }
}
