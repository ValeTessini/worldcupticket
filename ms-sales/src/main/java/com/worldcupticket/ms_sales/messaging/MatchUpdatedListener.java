package com.worldcupticket.ms_sales.messaging;

import java.util.List;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.worldcupticket.ms_sales.config.MatchEventsConfig;
import com.worldcupticket.ms_sales.domain.Order;
import com.worldcupticket.ms_sales.enums.Status;
import com.worldcupticket.ms_sales.repository.OrderRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class MatchUpdatedListener {

    private final OrderRepository orderRepository;
    private final OrderChangedPublisher orderChangedPublisher;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = MatchEventsConfig.MATCH_UPDATED_QUEUE)
    @Transactional(readOnly = true)
    public void onMatchUpdated(String payload) {
        try {
            JsonNode event = objectMapper.readTree(payload);
            String matchId = event.path("matchId").asText("");
            String action = event.path("action").asText("updated");
            if (matchId.isBlank()) {
                return;
            }

            List<Order> orders = orderRepository.findAll();
            for (Order order : orders) {
                if (order.getStatus() != Status.PENDING && order.getStatus() != Status.COMPLETED) {
                    continue;
                }
                if (order.getUserEmail() == null || order.getUserEmail().isBlank()) {
                    continue;
                }
                boolean affected = order.getItems().stream()
                    .anyMatch(item -> matchId.equals(item.getMatchId()));
                if (!affected) {
                    continue;
                }
                String subject = "Cambios en un partido de tu compra";
                String body = "Hola,\n\nEl partido " + matchId + " fue modificado por un administrador ("
                    + action + ").\nTu orden #" + order.getId()
                    + " puede verse afectada. Revisá tu historial y tus entradas en WorldCupTicket.";
                orderChangedPublisher.publish(order.getUserEmail(), subject, body);
            }
        } catch (Exception ex) {
            System.err.println("[ms-sales] Error procesando cambio de partido: " + ex.getMessage());
        }
    }
}
